package com.geo.agent.dto.response;

import com.geo.agent.model.AnalysisReport;
import com.geo.agent.model.ConversationPhase;
import com.geo.agent.model.ConversationSession;
import com.geo.agent.model.ExecutionMode;
import com.geo.agent.model.ProductInfo;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.Data;

@Data
public class SessionResponseDTO {
    private String sessionId;
    private String tenantId;
    private String projectId;
    /** 会话乐观锁版本，供客户端 If-Match / 冲突检测扩展使用 */
    private long version;
    private ConversationPhase phase;
    private ExecutionMode executionMode;
    private ProductInfo productInfo;
    private AnalysisReport report;
    private int iterationCount;
    private boolean awaitingConfirmation;
    private String pendingTask;
    private String planSummary;
    private List<String> pendingSkillHints;
    private List<String> selectedSkills;
    private String rolePrompt;
    private String ragHint;
    private Map<String, List<String>> stateMachine = new LinkedHashMap<>();
    private List<ConversationSession.PhaseTransition> phaseTransitions = new ArrayList<>();
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
    private List<ConversationSession.ChatMessage> history = new ArrayList<>();
}
