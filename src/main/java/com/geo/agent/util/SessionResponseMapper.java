package com.geo.agent.util;

import com.geo.agent.dto.response.SessionResponseDTO;
import com.geo.agent.model.ConversationPhase;
import com.geo.agent.model.ConversationSession;
import com.geo.agent.model.ExecutionMode;
import com.geo.agent.model.PlannedTask;
import com.geo.agent.model.ProductInfo;
import com.geo.agent.model.SkillExecutionContext;
import com.geo.agent.model.TaskPlan;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Maps session model to response DTO.
 */
public final class SessionResponseMapper {

    private SessionResponseMapper() {
    }

    /**
     * 尚未在后端持久化的会话 id：返回与 {@link ConversationSession} 初始状态一致的快照，便于前端首屏拉取不报 404。
     */
    public static SessionResponseDTO emptyState(String sessionId) {
        SessionResponseDTO dto = new SessionResponseDTO();
        dto.setSessionId(sessionId);
        dto.setTenantId(null);
        dto.setProjectId(null);
        dto.setVersion(0L);
        dto.setPhase(ConversationPhase.COLLECTING_INFO);
        dto.setExecutionMode(ExecutionMode.GUIDED);
        dto.setProductInfo(new ProductInfo());
        dto.setIterationCount(0);
        dto.setAwaitingConfirmation(false);
        dto.setPendingTask(null);
        dto.setPlanSummary(null);
        dto.setPendingSkillHints(new ArrayList<>());
        dto.setStateMachine(buildStateMachine());
        dto.setPhaseTransitions(new ArrayList<>());
        dto.setHistory(new ArrayList<>());
        return dto;
    }

    public static SessionResponseDTO fromSession(ConversationSession session) {
        SessionResponseDTO dto = new SessionResponseDTO();
        dto.setSessionId(session.getSessionId());
        dto.setTenantId(session.getTenantId());
        dto.setProjectId(session.getProjectId());
        dto.setVersion(session.getVersion());
        dto.setPhase(session.getPhase());
        dto.setExecutionMode(session.getExecutionMode());
        dto.setProductInfo(session.getProductInfo());
        dto.setReport(session.getReport());
        dto.setIterationCount(session.getIterationCount());
        TaskPlan plan = session.getTaskPlan();
        dto.setAwaitingConfirmation(plan != null && plan.isAwaitingConfirmation());
        PlannedTask currentTask = plan == null ? null : plan.currentTask();
        dto.setPendingTask(currentTask == null ? null : currentTask.getType().name());
        dto.setPlanSummary(plan == null ? null : plan.getSummary());
        dto.setPendingSkillHints(currentTask == null ? new ArrayList<>() : currentTask.getSkillHints());
        SkillExecutionContext context = session.getLatestSkillContext();
        if (context != null) {
            dto.setSelectedSkills(context.getSelectedSkills());
            dto.setRolePrompt(context.getRolePrompt());
            dto.setRagHint(context.getRagHint());
        }
        dto.setStateMachine(buildStateMachine());
        dto.setPhaseTransitions(session.getPhaseTransitions() == null ? new ArrayList<>() : session.getPhaseTransitions());
        dto.setCreatedAt(session.getCreatedAt());
        dto.setUpdatedAt(session.getUpdatedAt());
        dto.setHistory(session.getHistory() == null ? new ArrayList<>() : session.getHistory());
        return dto;
    }

    private static Map<String, List<String>> buildStateMachine() {
        Map<String, List<String>> transitions = new LinkedHashMap<>();
        transitions.put(ConversationPhase.COLLECTING_INFO.name(), List.of(
                ConversationPhase.ANALYZING.name(),
                ConversationPhase.COMPLETED.name()));
        transitions.put(ConversationPhase.ANALYZING.name(), List.of(
                ConversationPhase.SHOWING_RESULTS.name(),
                ConversationPhase.COLLECTING_INFO.name()));
        transitions.put(ConversationPhase.SHOWING_RESULTS.name(), List.of(
                ConversationPhase.ITERATING.name(),
                ConversationPhase.COMPLETED.name()));
        transitions.put(ConversationPhase.ITERATING.name(), List.of(
                ConversationPhase.SHOWING_RESULTS.name(),
                ConversationPhase.COMPLETED.name()));
        transitions.put(ConversationPhase.COMPLETED.name(), List.of(
                ConversationPhase.COLLECTING_INFO.name()));
        return transitions;
    }
}
