package com.geo.agent.controller;

import com.geo.agent.common.Result;
import com.geo.agent.common.ResultCode;
import com.geo.agent.dto.request.AnalyzeRequestDTO;
import com.geo.agent.dto.request.ChatActionRequestDTO;
import com.geo.agent.dto.request.ChatRequestDTO;
import com.geo.agent.dto.request.OptimizeRequestDTO;
import com.geo.agent.dto.request.TelemetryEventRequestDTO;
import com.geo.agent.dto.request.UpdateExecutionTaskDTO;
import com.geo.agent.dto.response.ChatResponseDTO;
import com.geo.agent.dto.response.SessionResponseDTO;
import com.geo.agent.model.AnalysisReport;
import com.geo.agent.model.Recommendation;
import com.geo.agent.service.DocumentExtractService;
import com.geo.agent.service.FlowMetricsService;
import com.geo.agent.service.GeoControllerService;
import com.geo.agent.service.TelemetryEventService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Validated
@Slf4j
@RestController
@RequestMapping({"/api/geo", "/api/v1/geo"})
@RequiredArgsConstructor
@Tag(name = "GEO Agent", description = "对话、分析、优化与报告（OpenAPI 契约）")
/**
 * GEO 对话与分析控制器。
 *
 * 职责：
 * - 提供 chat/analyze/optimize/report/session 五类接口。
 * 输入：
 * - 前端请求 DTO、sessionId 与自然语言消息。
 * 输出：
 * - 统一 Result 包装的业务响应。
 * 边界：
 * - 仅负责编排流程，不实现分析与优化细节算法。
 */
public class GeoAgentController {

    private final GeoControllerService geoControllerService;
    private final DocumentExtractService documentExtractService;
    private final TelemetryEventService telemetryEventService;
    private final FlowMetricsService flowMetricsService;

    /**
     * 职责：按会话阶段驱动一次对话流程。
     * 输入：ChatRequestDTO。
     * 输出：ChatResponseDTO（含 sessionId 与回复）。
     * 边界：不直接实现分析算法，仅调用下游服务。
     */
    @Operation(summary = "对话编排", description = "按会话阶段执行意图识别、计划确认与任务执行")
    @PostMapping("/chat")
    public ResponseEntity<Result<ChatResponseDTO>> chat(@Valid @RequestBody ChatRequestDTO request) {
        return ResponseEntity.ok(Result.success(geoControllerService.chat(request)));
    }

    @Operation(summary = "对话动作", description = "以结构化 action 触发确认/取消，不依赖命令文本")
    @PostMapping("/chat/action")
    public ResponseEntity<Result<ChatResponseDTO>> chatAction(@Valid @RequestBody ChatActionRequestDTO request) {
        return ResponseEntity.ok(Result.success(geoControllerService.chatAction(request)));
    }

    /**
     * 职责：显式触发分析与竞品分析。
     * 输入：AnalyzeRequestDTO。
     * 输出：AnalysisReport。
     * 边界：不做复杂文本推理，推理由服务层承担。
     */
    @Operation(summary = "内容分析", description = "五维评分与竞品摘要")
    @PostMapping("/analyze")
    public ResponseEntity<Result<AnalysisReport>> analyze(@Valid @RequestBody AnalyzeRequestDTO request) {
        return ResponseEntity.ok(Result.success(geoControllerService.analyze(request)));
    }

    /**
     * 职责：显式触发优化建议生成。
     * 输入：OptimizeRequestDTO。
     * 输出：Recommendation。
     * 边界：不维护平台策略细节，交由优化服务处理。
     */
    @Operation(summary = "生成优化建议", description = "基于分析报告的多平台 GEO 建议")
    @PostMapping("/optimize")
    public ResponseEntity<Result<Recommendation>> optimize(@Valid @RequestBody OptimizeRequestDTO request) {
        return ResponseEntity.ok(Result.success(geoControllerService.optimize(request)));
    }

    @Operation(
            summary = "查询会话",
            description = "返回阶段、计划、报告与版本等状态；若该编号尚未有任何写操作，返回空快照（200），不视为错误")
    @GetMapping("/session/{sessionId}")
    public ResponseEntity<Result<SessionResponseDTO>> getSession(@PathVariable String sessionId) {
        return ResponseEntity.ok(Result.success(geoControllerService.getSession(sessionId)));
    }

    @Operation(summary = "查询状态机视图", description = "返回当前阶段、可转移关系与最近流转轨迹")
    @GetMapping("/session/{sessionId}/state-machine")
    public ResponseEntity<Result<java.util.Map<String, Object>>> getSessionStateMachine(@PathVariable String sessionId) {
        SessionResponseDTO session = geoControllerService.getSession(sessionId);
        java.util.Map<String, Object> payload = new java.util.LinkedHashMap<>();
        payload.put("sessionId", session.getSessionId());
        payload.put("currentPhase", session.getPhase());
        payload.put("awaitingConfirmation", session.isAwaitingConfirmation());
        payload.put("pendingTask", session.getPendingTask());
        payload.put("stateMachine", session.getStateMachine());
        payload.put("phaseTransitions", session.getPhaseTransitions());
        return ResponseEntity.ok(Result.success(payload));
    }

    /**
     * 职责：返回流程指标快照（内存计数，重启清零）。
     * 输入：无。
     * 输出：Map。
     * 边界：仅用于 1.0 观测，非生产级监控后端。
     */
    @Operation(summary = "上报前端埋点", description = "接收前端事件埋点并在进程内聚合")
    @PostMapping("/metrics/events")
    public ResponseEntity<Result<Void>> trackTelemetryEvent(@Valid @RequestBody TelemetryEventRequestDTO request) {
        telemetryEventService.track(request);
        return ResponseEntity.ok(Result.success(null));
    }

    @Operation(summary = "查询埋点聚合", description = "返回前端埋点计数与最近事件（内存，重启清零）")
    @GetMapping("/metrics/events")
    public ResponseEntity<Result<java.util.Map<String, Object>>> getTelemetryEventMetrics() {
        return ResponseEntity.ok(Result.success(telemetryEventService.snapshot()));
    }

    @Operation(summary = "查询KPI快照", description = "返回流程KPI与埋点统计聚合（内存窗口）")
    @GetMapping("/metrics/kpi")
    public ResponseEntity<Result<java.util.Map<String, Object>>> getKpiSnapshot() {
        java.util.Map<String, Object> payload = new java.util.LinkedHashMap<>();
        payload.put("flow", flowMetricsService.snapshot());
        payload.put("telemetry", telemetryEventService.kpiSnapshot());
        return ResponseEntity.ok(Result.success(payload));
    }

    /**
     * 职责：导出报告并沉淀模板缓存。
     * 输入：sessionId。
     * 输出：AnalysisReport。
     * 边界：不生成新报告，仅读取既有结果并导出。
     */
    @Operation(summary = "导出报告", description = "读取会话报告并沉淀模板缓存")
    @PostMapping("/report/{sessionId}")
    public ResponseEntity<Result<AnalysisReport>> exportReport(@PathVariable String sessionId) {
        return geoControllerService.exportReport(sessionId)
                .map(report -> ResponseEntity.ok(Result.success(report)))
                .orElseGet(() -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                        .body(Result.error(ResultCode.NOT_FOUND, "report/session/category not found")));
    }

    @Operation(summary = "更新执行任务", description = "更新报告执行清单中的任务状态、负责人与复盘备注")
    @PostMapping("/report/{sessionId}/task")
    public ResponseEntity<Result<?>> updateExecutionTask(
            @PathVariable String sessionId,
            @Valid @RequestBody UpdateExecutionTaskDTO request) {
        GeoControllerService.UpdateExecutionTaskResult result = geoControllerService.updateExecutionTask(sessionId, request);
        return switch (result.status()) {
            case UPDATED -> ResponseEntity.ok(Result.success(result.report()));
            case CONFLICT -> ResponseEntity.status(HttpStatus.CONFLICT)
                    .body(Result.error(
                            ResultCode.CONFLICT,
                            "session version conflict",
                            java.util.Map.of(
                                    "latestVersion", result.latestVersion(),
                                    "nextAction", "REFRESH_AND_RETRY",
                                    "hint", "请先刷新会话后重试本次任务更新")));
            case NOT_FOUND -> ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(Result.error(ResultCode.NOT_FOUND, "report/session/task not found"));
        };
    }

    @Operation(summary = "解析文档", description = "提取 pdf/docx/pptx/txt 等文档文本，供分析输入使用")
    @PostMapping("/document/extract")
    public ResponseEntity<Result<java.util.Map<String, Object>>> extractDocument(@RequestParam("file") MultipartFile file) {
        try {
            return ResponseEntity.ok(Result.success(documentExtractService.extract(file)));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Result.error(ResultCode.BAD_REQUEST, e.getMessage()));
        }
    }
}
