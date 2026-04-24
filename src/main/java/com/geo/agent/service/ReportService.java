package com.geo.agent.service;

import com.geo.agent.model.AnalysisReport;
import com.geo.agent.model.ConversationPhase;
import com.geo.agent.model.ConversationSession;
import java.time.Duration;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Optional;
import java.util.Objects;
import java.util.stream.Collectors;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.RedisConnectionFailureException;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
/**
 * 报告持久化服务。
 *
 * 职责：
 * - 负责 AnalysisReport 在 Redis 的保存与读取。
 * 输入：
 * - AnalysisReport 或 sessionId。
 * 输出：
 * - 已保存报告或读取到的报告对象。
 * 边界：
 * - 不负责报告内容生成，仅负责存取。
 */
public class ReportService {

    private static final String REPORT_PREFIX = "geo:report:";
    private static final Duration EXPIRE = Duration.ofDays(7);

    private final RedisTemplate<String, Object> redisTemplate;
    private final ConversationSessionService sessionService;
    private final CacheService cacheService;
    private final ConcurrentHashMap<String, AnalysisReport> localFallback = new ConcurrentHashMap<>();

    /**
     * 职责：保存报告到 Redis。
     * 输入：AnalysisReport。
     * 输出：无（写入存储）。
     * 边界：sessionId 为空时直接忽略。
     */
    public void save(AnalysisReport report) {
        if (report == null || report.getSessionId() == null || report.getSessionId().isBlank()) {
            return;
        }
        try {
            redisTemplate.opsForValue().set(
                    Objects.requireNonNull(key(report.getSessionId())),
                    report,
                    Objects.requireNonNull(EXPIRE));
            localFallback.put(report.getSessionId(), report);
        } catch (RedisConnectionFailureException ignored) {
            log.warn("Redis unavailable when saving report, sessionId={}", report.getSessionId());
            localFallback.put(report.getSessionId(), report);
        }
    }

    /**
     * 职责：按会话 ID 读取报告。
     * 输入：sessionId。
     * 输出：AnalysisReport 或 null。
     * 边界：Redis 不可用时返回 null 并记录日志。
     */
    public AnalysisReport get(String sessionId) {
        try {
            Object report = redisTemplate.opsForValue().get(Objects.requireNonNull(key(sessionId)));
            if (report instanceof AnalysisReport analysisReport) {
                localFallback.put(sessionId, analysisReport);
                return analysisReport;
            }
        } catch (RedisConnectionFailureException ignored) {
            log.warn("Redis unavailable when reading report, sessionId={}", sessionId);
            return localFallback.get(sessionId);
        }
        return localFallback.get(sessionId);
    }

    /**
     * Export report and persist reusable templates.
     */
    public Optional<AnalysisReport> export(String sessionId) {
        AnalysisReport report = get(sessionId);
        ConversationSession session = sessionService.get(sessionId);
        if (report == null || session == null || session.getProductInfo() == null
                || session.getProductInfo().getCategory() == null) {
            return Optional.empty();
        }
        String category = session.getProductInfo().getCategory();
        String framework = "5维度分析："
                + report.getDimensions().stream()
                        .map(AnalysisReport.DimensionScore::getName)
                        .collect(Collectors.joining("、"));
        cacheService.saveFramework(category, "framework", framework);
        if (report.getRecommendation() != null && report.getRecommendation().getPlatformAdvices() != null) {
            report.getRecommendation().getPlatformAdvices().forEach(advice ->
                    cacheService.saveSuggestion(category, advice.getPlatform(), String.join("；", advice.getActions())));
        }
        session.setPhase(ConversationPhase.COMPLETED);
        sessionService.save(session);
        return Optional.of(report);
    }

    private String key(String sessionId) {
        return REPORT_PREFIX + sessionId;
    }
}
