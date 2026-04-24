package com.geo.agent.service;

import com.geo.agent.dto.request.AnalyzeRequestDTO;
import com.geo.agent.dto.request.ChatActionRequestDTO;
import com.geo.agent.dto.request.ChatRequestDTO;
import com.geo.agent.dto.request.OptimizeRequestDTO;
import com.geo.agent.dto.request.UpdateExecutionTaskDTO;
import com.geo.agent.dto.response.ChatResponseDTO;
import com.geo.agent.dto.response.SessionResponseDTO;
import com.geo.agent.model.AnalysisReport;
import com.geo.agent.model.CompetitorAnalysis;
import com.geo.agent.model.ConversationPhase;
import com.geo.agent.model.ConversationSession;
import com.geo.agent.model.ExecutionMode;
import com.geo.agent.model.IntentResult;
import com.geo.agent.model.PlannedTask;
import com.geo.agent.model.ProductInfo;
import com.geo.agent.model.Recommendation;
import com.geo.agent.model.SkillExecutionContext;
import com.geo.agent.model.TaskPlan;
import com.geo.agent.model.TaskStepResult;
import com.geo.agent.model.TaskType;
import com.geo.agent.util.OptimizeRequestMapper;
import com.geo.agent.util.PlatformDefaults;
import com.geo.agent.util.ProductInfoMapper;
import com.geo.agent.util.ProductInfoParser;
import com.geo.agent.util.SessionResponseMapper;
import com.geo.agent.util.StringUtils;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Optional;
import org.springframework.stereotype.Service;

/**
 * Use-case service for controller endpoints.
 */
@Service
public class GeoControllerService {

    private static final String DEFAULT_SESSION = "default-session";

    private final AnalyzerService analyzerService;
    private final CompetitorService competitorService;
    private final OptimizerService optimizerService;
    private final ReportService reportService;
    private final ConversationSessionService sessionService;
    private final MemoryService memoryService;
    private final ProductInfoParser productInfoParser;
    private final IntentAnalysisService intentAnalysisService;
    private final TaskPlanningService taskPlanningService;
    private final StepReflectionService stepReflectionService;
    private final SkillOrchestrationService skillOrchestrationService;
    private final FlowMetricsService flowMetricsService;

    public GeoControllerService(
            AnalyzerService analyzerService,
            CompetitorService competitorService,
            OptimizerService optimizerService,
            ReportService reportService,
            ConversationSessionService sessionService,
            MemoryService memoryService,
            ProductInfoParser productInfoParser,
            IntentAnalysisService intentAnalysisService,
            TaskPlanningService taskPlanningService,
            StepReflectionService stepReflectionService,
            SkillOrchestrationService skillOrchestrationService,
            FlowMetricsService flowMetricsService) {
        this.analyzerService = analyzerService;
        this.competitorService = competitorService;
        this.optimizerService = optimizerService;
        this.reportService = reportService;
        this.sessionService = sessionService;
        this.memoryService = memoryService;
        this.productInfoParser = productInfoParser;
        this.intentAnalysisService = intentAnalysisService;
        this.taskPlanningService = taskPlanningService;
        this.stepReflectionService = stepReflectionService;
        this.skillOrchestrationService = skillOrchestrationService;
        this.flowMetricsService = flowMetricsService;
    }

    public ChatResponseDTO chat(ChatRequestDTO request) {
        String sessionId = normalizeSessionId(request.getSessionId());
        ConversationSession session = sessionService.getOrCreate(sessionId);
        bindSessionScope(session, request.getTenantId(), request.getProjectId());
        ProductInfo info = session.getProductInfo() == null ? new ProductInfo() : session.getProductInfo();
        productInfoParser.fillFromMessage(info, request.getMessage());
        session.setProductInfo(info);

        memoryService.hydrateShortTermFromLongTerm(sessionId);
        memoryService.addShortTerm(sessionId, "user", request.getMessage());

        String answer;
        if (isPlanConfirmationTurn(session)) {
            answer = continuePlannedTask(session, request.getMessage());
        } else {
            answer = buildPlanAndAskConfirmation(session, request.getMessage());
        }

        memoryService.addShortTerm(sessionId, "assistant", answer);
        sessionService.addHistoryBatch(
                sessionId,
                new ConversationSession.ChatMessage("user", request.getMessage()),
                new ConversationSession.ChatMessage("assistant", answer));
        memoryService.maybeSummarize(sessionId);
        sessionService.save(session);
        return new ChatResponseDTO(sessionId, answer);
    }

    public ChatResponseDTO chatAction(ChatActionRequestDTO request) {
        String sessionId = normalizeSessionId(request.getSessionId());
        ConversationSession session = sessionService.getOrCreate(sessionId);

        String action = request.getAction() == null ? "" : request.getAction().trim().toUpperCase();
        String mappedMessage = switch (action) {
            case "CONFIRM" -> "/confirm";
            case "CANCEL" -> "/cancel";
            default -> request.getAction();
        };

        memoryService.hydrateShortTermFromLongTerm(sessionId);
        String answer;
        if (!isPlanConfirmationTurn(session)) {
            answer = "当前没有待确认计划。请先描述目标，我会先给出计划再让你确认。";
        } else {
            answer = continuePlannedTask(session, mappedMessage);
            memoryService.addShortTerm(sessionId, "user", "[action] " + action);
            sessionService.addHistory(sessionId, "user", "[action] " + action);
        }

        memoryService.addShortTerm(sessionId, "assistant", answer);
        sessionService.addHistory(sessionId, "assistant", answer);
        memoryService.maybeSummarize(sessionId);
        sessionService.save(session);
        return new ChatResponseDTO(sessionId, answer);
    }

    public AnalysisReport analyze(AnalyzeRequestDTO request) {
        String sessionId = normalizeSessionId(request.getSessionId());
        ProductInfo product = ProductInfoMapper.fromAnalyzeRequest(request);

        AnalysisReport report = analyzerService.analyze(sessionId, product);
        CompetitorAnalysis competitorAnalysis = competitorService.analyze(sessionId, product);
        report.setCompetitorAnalysis(competitorAnalysis);
        reportService.save(report);
        ConversationSession session = sessionService.getOrCreate(sessionId);
        bindSessionScope(session, request.getTenantId(), request.getProjectId());
        session.setProductInfo(product);
        session.setReport(report);
        transitionPhase(session, ConversationPhase.SHOWING_RESULTS, "analyze_completed");
        String completion = "分析完成，总分：" + report.getOverallScore();
        memoryService.addShortTerm(sessionId, "assistant", completion);
        sessionService.addHistory(sessionId, "assistant", completion);
        sessionService.save(session);
        return report;
    }

    public Recommendation optimize(OptimizeRequestDTO request) {
        String sessionId = normalizeSessionId(request.getSessionId());
        AnalysisReport report = OptimizeRequestMapper.toAnalysisReport(request);
        Recommendation recommendation = optimizerService.generate(sessionId, report, request.getPlatforms());
        report.setRecommendation(recommendation);
        reportService.save(report);
        ConversationSession session = sessionService.getOrCreate(sessionId);
        bindSessionScope(session, request.getTenantId(), request.getProjectId());
        session.setReport(report);
        session.setIterationCount(session.getIterationCount() + 1);
        transitionPhase(session, ConversationPhase.ITERATING, "optimize_completed");
        memoryService.addShortTerm(sessionId, "assistant", "优化建议生成完成");
        sessionService.addHistory(sessionId, "assistant", "优化建议生成完成");
        sessionService.save(session);
        return recommendation;
    }

    public SessionResponseDTO getSession(String sessionId) {
        String id = normalizeSessionId(sessionId);
        ConversationSession session = sessionService.get(id);
        if (session == null) {
            return SessionResponseMapper.emptyState(id);
        }
        return SessionResponseMapper.fromSession(session);
    }

    public Optional<AnalysisReport> exportReport(String sessionId) {
        Optional<AnalysisReport> out = reportService.export(sessionId);
        out.ifPresent(r -> flowMetricsService.recordExportSucceeded());
        return out;
    }

    public UpdateExecutionTaskResult updateExecutionTask(String sessionId, UpdateExecutionTaskDTO request) {
        ConversationSession session = sessionService.get(sessionId);
        if (session == null) {
            return UpdateExecutionTaskResult.notFound();
        }
        if (request.getSessionVersion() != null && request.getSessionVersion() != session.getVersion()) {
            return UpdateExecutionTaskResult.conflict(session.getVersion());
        }
        AnalysisReport report = session.getReport() == null ? reportService.get(sessionId) : session.getReport();
        if (report == null || report.getExecutionPlan() == null) {
            return UpdateExecutionTaskResult.notFound();
        }
        int idx = request.getTaskIndex();
        if (idx < 0 || idx >= report.getExecutionPlan().size()) {
            return UpdateExecutionTaskResult.notFound();
        }
        AnalysisReport.ExecutionTaskItem task = report.getExecutionPlan().get(idx);
        task.setStatus(request.getStatus());
        if (StringUtils.notBlank(request.getOwner())) {
            task.setOwner(request.getOwner());
        }
        if (StringUtils.notBlank(request.getDueWindow())) {
            task.setDueWindow(request.getDueWindow());
        }
        if (StringUtils.notBlank(request.getReviewNote())) {
            if (task.getReviewNotes() == null) {
                task.setReviewNotes(new ArrayList<>());
            }
            task.getReviewNotes().add(request.getReviewNote());
        }
        if (StringUtils.notBlank(request.getResultMetric())) {
            task.setResultMetric(request.getResultMetric());
        }
        if (StringUtils.notBlank(request.getBlockedReason())) {
            task.setBlockedReason(request.getBlockedReason());
        } else if (!"BLOCKED".equalsIgnoreCase(request.getStatus())) {
            task.setBlockedReason(null);
        }
        task.setUpdatedAt(LocalDateTime.now().toString());
        report.setWeeklyReviewSummary(buildWeeklyReviewSummary(report.getExecutionPlan()));
        session.setReport(report);
        sessionService.save(session);
        reportService.save(report);
        return UpdateExecutionTaskResult.updated(report, session.getVersion());
    }

    public record UpdateExecutionTaskResult(UpdateTaskStatus status, AnalysisReport report, long latestVersion) {
        public static UpdateExecutionTaskResult updated(AnalysisReport report, long latestVersion) {
            return new UpdateExecutionTaskResult(UpdateTaskStatus.UPDATED, report, latestVersion);
        }

        public static UpdateExecutionTaskResult notFound() {
            return new UpdateExecutionTaskResult(UpdateTaskStatus.NOT_FOUND, null, -1L);
        }

        public static UpdateExecutionTaskResult conflict(long latestVersion) {
            return new UpdateExecutionTaskResult(UpdateTaskStatus.CONFLICT, null, latestVersion);
        }
    }

    public enum UpdateTaskStatus {
        UPDATED,
        NOT_FOUND,
        CONFLICT
    }

    private String buildWeeklyReviewSummary(java.util.List<AnalysisReport.ExecutionTaskItem> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return "本周暂无执行任务。";
        }
        long done = tasks.stream().filter(t -> "DONE".equalsIgnoreCase(t.getStatus())).count();
        long blocked = tasks.stream().filter(t -> "BLOCKED".equalsIgnoreCase(t.getStatus())).count();
        long inProgress = tasks.stream().filter(t -> "IN_PROGRESS".equalsIgnoreCase(t.getStatus())).count();
        return "本周任务进度：已完成 " + done + " 项，进行中 " + inProgress + " 项，阻塞 " + blocked
                + " 项。建议优先排除阻塞项并核对结果指标。";
    }

    private String normalizeSessionId(String sessionId) {
        return StringUtils.isBlank(sessionId) ? DEFAULT_SESSION : sessionId;
    }

    private boolean isPlanConfirmationTurn(ConversationSession session) {
        TaskPlan plan = session.getTaskPlan();
        return plan != null && plan.isAwaitingConfirmation() && !plan.completed();
    }

    private String buildPlanAndAskConfirmation(ConversationSession session, String userMessage) {
        IntentResult intent = intentAnalysisService.analyze(userMessage, session);
        TaskPlan plan = taskPlanningService.build(intent, session);
        session.setTaskPlan(plan);
        flowMetricsService.recordPlanCreated();
        transitionPhase(session, ConversationPhase.COLLECTING_INFO, "plan_created");
        if (session.getExecutionMode() == ExecutionMode.AUTO) {
            flowMetricsService.recordPlanConfirmed();
            return executeCurrentTask(session);
        }
        PlannedTask task = plan.currentTask();
        String taskName = task == null ? "无任务" : task.getDescription();
        return "意图识别完成：" + intent.getIntentType()
                + "。当前计划：" + plan.getSummary()
                + "。下一步将执行【" + taskName + "】。请点击界面上的“确认/取消”按钮继续（仍兼容输入 `/confirm`、`/cancel`）。";
    }

    private String continuePlannedTask(ConversationSession session, String userMessage) {
        if (isCancelCommand(userMessage)) {
            session.setTaskPlan(null);
            flowMetricsService.recordPlanCancelled();
            return "已取消当前计划。请重新描述你希望执行的 GEO 任务。";
        }
        if (!isConfirmCommand(userMessage)) {
            PlannedTask current = session.getTaskPlan() == null ? null : session.getTaskPlan().currentTask();
            String next = current == null ? "当前没有可执行任务" : current.getDescription();
            return "我已准备好执行下一步【" + next + "】。请点击界面上的“确认/取消”按钮继续（仍兼容输入 `/confirm`、`/cancel`）。";
        }
        flowMetricsService.recordPlanConfirmed();
        return executeCurrentTask(session);
    }

    private String executeCurrentTask(ConversationSession session) {
        TaskPlan plan = session.getTaskPlan();
        if (plan == null || plan.completed()) {
            session.setTaskPlan(null);
            return "当前任务已全部完成。可继续提出新的分析或优化请求。";
        }
        PlannedTask task = plan.currentTask();
        TaskStepResult step = executeTaskWithResult(session, task);
        String result = step.message();
        plan.setLatestReflection(stepReflectionService.reflect(session, task, result));
        if (step.advancePlan()) {
            if (task != null) {
                recordTaskSuccessMetric(task.getType());
            }
            plan.setCurrentIndex(plan.getCurrentIndex() + 1);
        }
        if (plan.completed()) {
            plan.setAwaitingConfirmation(false);
            flowMetricsService.recordPlanRoundCompleted();
            return result + "\n\n本轮任务已完成。若需继续，请直接描述下一步目标。";
        }
        plan.setAwaitingConfirmation(session.getExecutionMode() == ExecutionMode.GUIDED);
        if (session.getExecutionMode() == ExecutionMode.AUTO && step.advancePlan()) {
            return result + "\n\n" + executeCurrentTask(session);
        }
        PlannedTask next = plan.currentTask();
        return result + "\n\n下一步计划：【" + next.getDescription() + "】。请点击界面上的“确认”按钮继续（仍兼容输入 `/confirm`）。";
    }

    private void recordTaskSuccessMetric(TaskType type) {
        if (type == null) {
            return;
        }
        switch (type) {
            case ANALYZE -> flowMetricsService.recordTaskAnalyzeSucceeded();
            case OPTIMIZE -> flowMetricsService.recordTaskOptimizeSucceeded();
            case COMPLETE -> flowMetricsService.recordTaskFlowCompleteSucceeded();
            default -> {
                // ASK_INFO 等不计入“专业任务成功”计数，降低噪音
            }
        }
    }

    private TaskStepResult executeTaskWithResult(ConversationSession session, PlannedTask task) {
        if (task == null) {
            return TaskStepResult.ok("当前任务为空，请重新规划。");
        }
        return switch (task.getType()) {
            case ASK_INFO -> {
                transitionPhase(session, ConversationPhase.COLLECTING_INFO, "ask_info_step");
                yield TaskStepResult.ok("请先补充完整信息：产品名称、品类、定位、目标用户、内容素材。");
            }
            case ANALYZE -> executeAnalyzeStep(session);
            case OPTIMIZE -> executeOptimizeStep(session);
            case COMPLETE -> {
                transitionPhase(session, ConversationPhase.COMPLETED, "plan_marked_complete");
                yield TaskStepResult.ok("流程已确认完成。可调用 POST /api/geo/report/" + session.getSessionId() + " 导出报告。");
            }
        };
    }

    private TaskStepResult executeAnalyzeStep(ConversationSession session) {
        ProductInfo info = session.getProductInfo() == null ? new ProductInfo() : session.getProductInfo();
        if (!productInfoParser.hasBasicInfo(info) || StringUtils.isBlank(info.getContent())) {
            transitionPhase(session, ConversationPhase.COLLECTING_INFO, "analyze_info_missing");
            TaskPlan plan = session.getTaskPlan();
            if (plan != null) {
                plan.insertTaskAtCurrent(taskPlanningService.newAskInfoFallbackTask());
            }
            flowMetricsService.recordFallbackAskInfoInserted();
            return TaskStepResult.hold(
                    "分析前信息不足，已在当前计划中插入「补全信息」步骤。请补充后点击“确认”按钮继续（仍兼容输入 `/confirm`）。");
        }
        SkillExecutionContext executionContext = skillOrchestrationService.forAnalyze(info);
        session.setLatestSkillContext(executionContext);
        sessionService.addHistory(session.getSessionId(), "system", executionContext.getGuidancePrompt());
        transitionPhase(session, ConversationPhase.ANALYZING, "analyze_started");
        AnalysisReport report = analyzerService.analyze(session.getSessionId(), info);
        report.setCompetitorAnalysis(competitorService.analyze(session.getSessionId(), info));
        String reportRaw = report.getRawResult() == null ? "" : report.getRawResult();
        report.setRawResult(reportRaw
                + "\n[skillContext] selectedSkills=" + String.join(",", executionContext.getSelectedSkills())
                + "; rolePrompt=" + executionContext.getRolePrompt()
                + "; ragHint=" + executionContext.getRagHint());
        reportService.save(report);
        session.setReport(report);
        transitionPhase(session, ConversationPhase.SHOWING_RESULTS, "analyze_report_ready");
        return TaskStepResult.ok("分析师已完成报告，总分：" + report.getOverallScore()
                + "。已使用技能：" + String.join("、", executionContext.getSelectedSkills()) + "。");
    }

    private TaskStepResult executeOptimizeStep(ConversationSession session) {
        AnalysisReport report = session.getReport() == null ? reportService.get(session.getSessionId()) : session.getReport();
        if (report == null) {
            transitionPhase(session, ConversationPhase.ANALYZING, "optimize_missing_report");
            TaskPlan plan = session.getTaskPlan();
            if (plan != null) {
                plan.insertTaskAtCurrent(taskPlanningService.newAnalyzeFallbackTask());
            }
            flowMetricsService.recordFallbackAnalyzeInserted();
            return TaskStepResult.hold(
                    "当前没有分析报告，已在当前计划中插入「分析」步骤。请先完成分析，再点击“确认”按钮继续（仍兼容输入 `/confirm`）。");
        }
        SkillExecutionContext executionContext =
                skillOrchestrationService.forOptimize(report, PlatformDefaults.PLATFORMS);
        session.setLatestSkillContext(executionContext);
        sessionService.addHistory(session.getSessionId(), "system", executionContext.getGuidancePrompt());
        Recommendation recommendation =
                optimizerService.generate(session.getSessionId(), report, PlatformDefaults.PLATFORMS);
        String recommendationRaw = recommendation.getRawResult() == null ? "" : recommendation.getRawResult();
        recommendation.setRawResult(recommendationRaw
                + "\n[skillContext] selectedSkills=" + String.join(",", executionContext.getSelectedSkills())
                + "; rolePrompt=" + executionContext.getRolePrompt()
                + "; ragHint=" + executionContext.getRagHint());
        report.setRecommendation(recommendation);
        reportService.save(report);
        session.setReport(report);
        session.setIterationCount(session.getIterationCount() + 1);
        transitionPhase(session, ConversationPhase.ITERATING, "optimize_recommendation_ready");
        return TaskStepResult.ok("优化师已基于分析报告生成建议，当前第 " + session.getIterationCount()
                + " 轮。已使用技能：" + String.join("、", executionContext.getSelectedSkills()) + "。");
    }

    private void transitionPhase(ConversationSession session, ConversationPhase next, String reason) {
        if (session == null || next == null) {
            return;
        }
        ConversationPhase current = session.getPhase();
        if (current == next) {
            return;
        }
        if (session.getPhaseTransitions() == null) {
            session.setPhaseTransitions(new ArrayList<>());
        }
        session.getPhaseTransitions().add(0, new ConversationSession.PhaseTransition(current, next, reason));
        while (session.getPhaseTransitions().size() > 50) {
            session.getPhaseTransitions().remove(session.getPhaseTransitions().size() - 1);
        }
        session.setPhase(next);
    }

    private boolean containsAny(String value, String... keywords) {
        String lower = value == null ? "" : value.toLowerCase();
        for (String keyword : keywords) {
            if (lower.contains(keyword.toLowerCase())) {
                return true;
            }
        }
        return false;
    }

    private boolean isConfirmCommand(String userMessage) {
        if (userMessage == null) {
            return false;
        }
        String normalized = userMessage.trim().toLowerCase();
        return "/confirm".equals(normalized)
                || containsAny(normalized, "确认执行", "继续执行");
    }

    private boolean isCancelCommand(String userMessage) {
        if (userMessage == null) {
            return false;
        }
        String normalized = userMessage.trim().toLowerCase();
        return "/cancel".equals(normalized)
                || containsAny(normalized, "取消计划", "终止计划");
    }

    private void bindSessionScope(ConversationSession session, String tenantId, String projectId) {
        if (session == null) {
            return;
        }
        if (StringUtils.notBlank(tenantId)) {
            session.setTenantId(tenantId.trim());
        }
        if (StringUtils.notBlank(projectId)) {
            session.setProjectId(projectId.trim());
        }
    }
}
