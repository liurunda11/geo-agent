package com.geo.agent.model;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;

/**
 * 会话状态模型。
 *
 * 职责：
 * - 保存一次会话在多阶段流程中的完整状态快照。
 * 输入：
 * - 控制器与服务在各阶段写入的产品、报告、建议和历史消息。
 * 输出：
 * - 提供给会话查询、流程恢复和上下文构建使用。
 * 边界：
 * - 仅保存状态，不负责任何阶段流转判断。
 */
@Data
public class ConversationSession {
    private String sessionId;
    private String tenantId;
    private String projectId;
    /**
     * 乐观版本：每次成功持久化递增，便于多副本场景检测覆盖（见 Fowler Optimistic Offline Lock）。
     */
    private long version;
    private ConversationPhase phase = ConversationPhase.COLLECTING_INFO;
    private ExecutionMode executionMode = ExecutionMode.GUIDED;
    private ProductInfo productInfo = new ProductInfo();
    private AnalysisReport report;
    private Recommendation recommendation;
    private CompetitorAnalysis competitorAnalysis;
    private TaskPlan taskPlan;
    private SkillExecutionContext latestSkillContext;
    private int iterationCount;
    private String historySummary;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<ChatMessage> history = new ArrayList<>();
    /**
     * 阶段流转轨迹（最新在前），用于工作台追踪状态机行为。
     */
    private List<PhaseTransition> phaseTransitions = new ArrayList<>();

    /**
     * 会话历史消息模型。
     *
     * 职责：
     * - 描述单条对话消息的角色、内容和时间戳。
     * 输入：
     * - 来自用户或助手的消息内容。
     * 输出：
     * - 供短期记忆回填和历史展示复用。
     * 边界：
     * - 不处理消息去重、压缩和摘要逻辑。
     */
    @Data
    public static class ChatMessage {
        private String role;
        private String content;
        private long timestamp;

        public ChatMessage() {
        }

        /**
         * 职责：构造消息并自动写入当前时间戳。
         * 输入：role、content。
         * 输出：初始化完成的 ChatMessage。
         * 边界：不做内容合法性校验。
         */
        public ChatMessage(String role, String content) {
            this.role = role;
            this.content = content;
            this.timestamp = System.currentTimeMillis();
        }
    }

    @Data
    public static class PhaseTransition {
        private ConversationPhase from;
        private ConversationPhase to;
        private String reason;
        private long timestamp;

        public PhaseTransition() {
        }

        public PhaseTransition(ConversationPhase from, ConversationPhase to, String reason) {
            this.from = from;
            this.to = to;
            this.reason = reason;
            this.timestamp = System.currentTimeMillis();
        }
    }
}
