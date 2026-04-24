package com.geo.agent.service;

import com.geo.agent.model.ConversationSession;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
/**
 * 分层记忆服务（短期内存 + 长期会话）。
 *
 * 职责：
 * - 管理短期上下文、长期摘要和上下文拼接。
 * 输入：
 * - sessionId、role、content 与会话历史。
 * 输出：
 * - 可用于模型调用的上下文文本与记忆状态。
 * 边界：
 * - 不负责阶段流转，仅提供记忆能力。
 */
public class MemoryService {

    private static final int SHORT_TERM_SIZE = 20;
    private static final int LONG_TERM_FOR_SUMMARY = 40;

    private final ConcurrentHashMap<String, List<ChatMessage>> shortTermMemory = new ConcurrentHashMap<>();
    private final ConversationSessionService conversationSessionService;

    /**
     * 职责：追加短期记忆并控制窗口长度。
     * 输入：sessionId、role、content。
     * 输出：更新后的短期记忆。
     * 边界：不写入 Redis。
     */
    public void addShortTerm(String sessionId, String role, String content) {
        shortTermMemory.compute(sessionId, (k, v) -> {
            List<ChatMessage> list = v == null ? new ArrayList<>() : v;
            synchronized (list) {
                list.add(new ChatMessage(role, content, System.currentTimeMillis()));
                while (list.size() > SHORT_TERM_SIZE) {
                    list.remove(0);
                }
            }
            return list;
        });
    }

    /**
     * 职责：返回短期记忆快照。
     * 输入：sessionId。
     * 输出：ChatMessage 列表副本。
     * 边界：不返回内部可变引用。
     */
    private List<ChatMessage> getShortTerm(String sessionId) {
        List<ChatMessage> list = shortTermMemory.get(sessionId);
        if (list == null) {
            return new ArrayList<>();
        }
        synchronized (list) {
            return new ArrayList<>(list);
        }
    }

    private List<ConversationSession.ChatMessage> getLongTerm(String sessionId) {
        return conversationSessionService.getHistory(sessionId);
    }

    private String getSummary(String sessionId) {
        ConversationSession session = conversationSessionService.get(sessionId);
        return session == null ? "" : session.getHistorySummary();
    }

    public void addMemory(String sessionId, String role, String content) {
        addShortTerm(sessionId, role, content);
    }

    /**
     * 职责：从长期历史回填短期窗口。
     * 输入：sessionId。
     * 输出：更新后的短期记忆窗口。
     * 边界：仅在短期记忆为空时执行回填。
     */
    public void hydrateShortTermFromLongTerm(String sessionId) {
        List<ChatMessage> current = shortTermMemory.get(sessionId);
        if (current != null) {
            synchronized (current) {
                if (!current.isEmpty()) {
                    return;
                }
            }
        }
        List<ConversationSession.ChatMessage> history = getLongTerm(sessionId);
        if (history.isEmpty()) {
            return;
        }
        int start = Math.max(0, history.size() - SHORT_TERM_SIZE);
        for (int i = start; i < history.size(); i++) {
            ConversationSession.ChatMessage message = history.get(i);
            addShortTerm(sessionId, message.getRole(), message.getContent());
        }
        log.debug("Hydrated short-term memory from Redis, sessionId={}, size={}", sessionId, getShortTerm(sessionId).size());
    }

    /**
     * 职责：构建模型调用上下文提示词。
     * 输入：sessionId、userMessage。
     * 输出：拼接后的上下文文本。
     * 边界：不触发模型调用。
     */
    public String buildContextPrompt(String sessionId, String userMessage) {
        List<ChatMessage> shortTerm = getShortTerm(sessionId);
        StringBuilder sb = new StringBuilder();
        String summary = getSummary(sessionId);
        if (summary != null && !summary.isBlank()) {
            sb.append("历史摘要：").append(summary).append("\n");
        }
        if (!shortTerm.isEmpty()) {
            sb.append("最近对话：\n");
            for (ChatMessage message : shortTerm) {
                sb.append(message.getRole()).append(": ").append(message.getContent()).append("\n");
            }
        }
        sb.append("当前用户问题：").append(userMessage);
        return sb.toString();
    }

    /**
     * 职责：在历史达到阈值时更新摘要。
     * 输入：sessionId。
     * 输出：更新后的 historySummary。
     * 边界：摘要策略为轻量规则，不做复杂压缩。
     */
    public void maybeSummarize(String sessionId) {
        List<ConversationSession.ChatMessage> history = getLongTerm(sessionId);
        if (history.size() < LONG_TERM_FOR_SUMMARY) {
            return;
        }
        List<ConversationSession.ChatMessage> last = history.subList(Math.max(0, history.size() - 10), history.size());
        String summary = "近期对话聚焦于: " + last.stream()
                .map(item -> item.getRole() + ":" + item.getContent())
                .reduce((a, b) -> a + " | " + b)
                .orElse("");
        ConversationSession session = conversationSessionService.getOrCreate(sessionId);
        session.setHistorySummary(summary);
        conversationSessionService.save(session);
    }

    @Data
    @AllArgsConstructor
    public static class ChatMessage {
        private String role;
        private String content;
        private long timestamp;
    }
}
