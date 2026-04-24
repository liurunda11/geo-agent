package com.geo.agent.service;

import com.geo.agent.model.ConversationSession;
import com.geo.agent.redis.ResilientRedisValueOps;
import com.geo.agent.util.DateUtils;
import io.github.resilience4j.circuitbreaker.CallNotPermittedException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.locks.ReentrantLock;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.stereotype.Service;

@Service
@Slf4j
/**
 * 会话持久化服务。
 *
 * 职责：
 * - 封装会话在 Redis 的读写、合并与 TTL 策略。
 * 输入：
 * - ConversationSession、sessionId、history 更新请求。
 * 输出：
 * - 持久化后的会话状态和历史数据。
 * 边界：
 * - 不实现业务流程状态机，仅负责存储一致性。
 */
public class ConversationSessionService {

    private static final int LOCK_STRIPE_COUNT = 256;
    private static final String SESSION_PREFIX = "geo:session:";
    private static final Duration HISTORY_TTL = Duration.ofHours(24);
    private static final Duration PRODUCT_TTL = Duration.ofDays(7);
    private static final Duration REPORT_TTL = Duration.ofDays(30);

    private final ResilientRedisValueOps resilientRedis;
    private final Map<String, ConversationSession> localFallback = new ConcurrentHashMap<>();
    private final ReentrantLock[] sessionStripeLocks = new ReentrantLock[LOCK_STRIPE_COUNT];

    {
        for (int i = 0; i < LOCK_STRIPE_COUNT; i++) {
            sessionStripeLocks[i] = new ReentrantLock();
        }
    }

    public ConversationSessionService(ResilientRedisValueOps resilientRedis) {
        this.resilientRedis = resilientRedis;
    }

    private ReentrantLock lockFor(String sessionId) {
        int idx = Math.floorMod(Objects.hashCode(sessionId), LOCK_STRIPE_COUNT);
        return sessionStripeLocks[idx];
    }

    /**
     * 职责：读取会话，不存在则初始化创建。
     * 输入：sessionId。
     * 输出：可用会话对象。
     * 边界：创建后立即保存，但不写入业务字段。
     */
    public ConversationSession getOrCreate(String sessionId) {
        ConversationSession session = get(sessionId);
        if (session != null) {
            return session;
        }
        ReentrantLock lock = lockFor(sessionId);
        lock.lock();
        try {
            session = get(sessionId);
            if (session != null) {
                return session;
            }
            ConversationSession created = new ConversationSession();
            created.setSessionId(sessionId);
            created.setCreatedAt(DateUtils.now());
            created.setUpdatedAt(DateUtils.now());
            saveUnlocked(created);
            return created;
        } finally {
            lock.unlock();
        }
    }

    public ConversationSession get(String sessionId) {
        try {
            Object value = resilientRedis.get(Objects.requireNonNull(key(sessionId)));
            if (value instanceof ConversationSession conversationSession) {
                return conversationSession;
            }
        } catch (CallNotPermittedException e) {
            log.warn("Redis circuit open when reading session, sessionId={}", sessionId);
            return readFromLocal(sessionId);
        } catch (RedisConnectionFailureException e) {
            log.warn("Redis unavailable when reading session, sessionId={}", sessionId);
            return readFromLocal(sessionId);
        } catch (Exception e) {
            log.warn("Redis read failed, sessionId={}: {}", sessionId, e.getMessage());
            return readFromLocal(sessionId);
        }
        return readFromLocal(sessionId);
    }

    /**
     * 职责：保存会话并自动套用 TTL。
     * 输入：ConversationSession。
     * 输出：Redis 中更新后的会话记录。
     * 边界：Redis 不可用时仅记录日志并返回。
     */
    public void save(ConversationSession session) {
        if (session == null || session.getSessionId() == null || session.getSessionId().isBlank()) {
            return;
        }
        ReentrantLock lock = lockFor(session.getSessionId());
        lock.lock();
        try {
            saveUnlocked(session);
        } finally {
            lock.unlock();
        }
    }

    private void saveUnlocked(ConversationSession session) {
        try {
            ConversationSession existing = get(session.getSessionId());
            if (existing != null) {
                if ((session.getHistory() == null || session.getHistory().isEmpty())
                        && existing.getHistory() != null && !existing.getHistory().isEmpty()) {
                    session.setHistory(existing.getHistory());
                }
                if ((session.getHistorySummary() == null || session.getHistorySummary().isBlank())
                        && existing.getHistorySummary() != null && !existing.getHistorySummary().isBlank()) {
                    session.setHistorySummary(existing.getHistorySummary());
                }
                if (session.getCreatedAt() == null) {
                    session.setCreatedAt(existing.getCreatedAt());
                }
                if (session.getRecommendation() == null && existing.getRecommendation() != null) {
                    session.setRecommendation(existing.getRecommendation());
                }
                if (session.getCompetitorAnalysis() == null && existing.getCompetitorAnalysis() != null) {
                    session.setCompetitorAnalysis(existing.getCompetitorAnalysis());
                }
            }
            if (session.getCreatedAt() == null) {
                session.setCreatedAt(DateUtils.now());
            }
            session.setUpdatedAt(DateUtils.now());
            long nextVersion = existing == null ? 1L : existing.getVersion() + 1L;
            session.setVersion(nextVersion);
            resilientRedis.set(
                    Objects.requireNonNull(key(session.getSessionId())),
                    session,
                    Objects.requireNonNull(resolveTtl(session)));
            localFallback.put(session.getSessionId(), session);
        } catch (Exception e) {
            log.warn(
                    "Redis unavailable when saving session, sessionId={}: {}",
                    session.getSessionId(),
                    e.getMessage());
            localFallback.put(session.getSessionId(), session);
        }
    }

    /**
     * 职责：追加会话历史并控制长度上限。
     * 输入：sessionId、role、content。
     * 输出：更新后的历史消息集合。
     * 边界：仅保留最近 50 条历史。
     */
    public void addHistory(String sessionId, String role, String content) {
        ReentrantLock lock = lockFor(sessionId);
        lock.lock();
        try {
            ConversationSession session = get(sessionId);
            if (session == null) {
                session = new ConversationSession();
                session.setSessionId(sessionId);
                session.setCreatedAt(DateUtils.now());
                session.setUpdatedAt(DateUtils.now());
            }
            appendHistoryMessage(session, role, content);
            saveUnlocked(session);
        } finally {
            lock.unlock();
        }
    }

    /**
     * 单次写入多条历史，减少读改写往返。
     */
    public void addHistoryBatch(String sessionId, ConversationSession.ChatMessage... messages) {
        if (messages == null || messages.length == 0) {
            return;
        }
        ReentrantLock lock = lockFor(sessionId);
        lock.lock();
        try {
            ConversationSession session = get(sessionId);
            if (session == null) {
                session = new ConversationSession();
                session.setSessionId(sessionId);
                session.setCreatedAt(DateUtils.now());
                session.setUpdatedAt(DateUtils.now());
            }
            for (ConversationSession.ChatMessage message : messages) {
                if (message == null) {
                    continue;
                }
                appendHistoryMessage(session, message.getRole(), message.getContent());
            }
            saveUnlocked(session);
        } finally {
            lock.unlock();
        }
    }

    private void appendHistoryMessage(ConversationSession session, String role, String content) {
        if (session.getHistory() == null) {
            session.setHistory(new ArrayList<>());
        }
        session.getHistory()
                .add(new ConversationSession.ChatMessage(
                        role == null ? "user" : role.toLowerCase(), content));
        while (session.getHistory().size() > 50) {
            session.getHistory().remove(0);
        }
    }

    public List<ConversationSession.ChatMessage> getHistory(String sessionId) {
        ConversationSession session = get(sessionId);
        if (session == null || session.getHistory() == null) {
            return new ArrayList<>();
        }
        return new ArrayList<>(session.getHistory());
    }

    /**
     * 职责：根据会话内容决定 TTL。
     * 输入：ConversationSession。
     * 输出：Duration。
     * 边界：仅按固定优先级策略判断，不做动态学习。
     */
    private Duration resolveTtl(ConversationSession session) {
        if (session.getReport() != null
                || session.getRecommendation() != null
                || session.getCompetitorAnalysis() != null) {
            return REPORT_TTL;
        }
        if (session.getProductInfo() != null && isProductInfoFilled(session.getProductInfo())) {
            return PRODUCT_TTL;
        }
        return HISTORY_TTL;
    }

    private boolean isProductInfoFilled(com.geo.agent.model.ProductInfo productInfo) {
        return productInfo.getName() != null && !productInfo.getName().isBlank()
                && productInfo.getCategory() != null && !productInfo.getCategory().isBlank()
                && productInfo.getPositioning() != null && !productInfo.getPositioning().isBlank()
                && productInfo.getTargetUsers() != null && !productInfo.getTargetUsers().isBlank();
    }

    private String key(String sessionId) {
        return SESSION_PREFIX + sessionId;
    }

    private ConversationSession readFromLocal(String sessionId) {
        if (sessionId == null || sessionId.isBlank()) {
            return null;
        }
        return localFallback.get(sessionId);
    }
}
