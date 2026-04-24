package com.geo.agent.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.geo.agent.dto.request.ChatRequestDTO;
import com.geo.agent.dto.response.ChatResponseDTO;
import com.geo.agent.model.AnalysisReport;
import com.geo.agent.model.CompetitorAnalysis;
import com.geo.agent.model.ConversationSession;
import com.geo.agent.model.PlannedTask;
import com.geo.agent.model.ProductInfo;
import com.geo.agent.model.SkillExecutionContext;
import com.geo.agent.model.StepReflection;
import com.geo.agent.model.TaskPlan;
import com.geo.agent.model.TaskType;
import com.geo.agent.util.ProductInfoParser;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class GeoControllerServiceTest {

    @Mock
    private AnalyzerService analyzerService;
    @Mock
    private CompetitorService competitorService;
    @Mock
    private OptimizerService optimizerService;
    @Mock
    private ReportService reportService;
    @Mock
    private ConversationSessionService sessionService;
    @Mock
    private MemoryService memoryService;
    @Mock
    private ProductInfoParser productInfoParser;
    @Mock
    private IntentAnalysisService intentAnalysisService;
    @Mock
    private TaskPlanningService taskPlanningService;
    @Mock
    private StepReflectionService stepReflectionService;
    @Mock
    private SkillOrchestrationService skillOrchestrationService;
    @Mock
    private FlowMetricsService flowMetricsService;

    private GeoControllerService geoControllerService;

    @BeforeEach
    void setUp() {
        geoControllerService = new GeoControllerService(
                analyzerService,
                competitorService,
                optimizerService,
                reportService,
                sessionService,
                memoryService,
                productInfoParser,
                intentAnalysisService,
                taskPlanningService,
                stepReflectionService,
                skillOrchestrationService,
                flowMetricsService);
    }

    @Test
    void chatConfirmShouldRunSkillOrchestrationBeforeAnalyzeExecution() {
        ConversationSession session = new ConversationSession();
        session.setSessionId("s1");
        ProductInfo info = new ProductInfo();
        info.setName("X学习机");
        info.setCategory("教育硬件");
        info.setPositioning("AI学习");
        info.setTargetUsers("家长");
        info.setContent("测试内容");
        session.setProductInfo(info);

        PlannedTask analyzeTask = new PlannedTask();
        analyzeTask.setType(TaskType.ANALYZE);
        analyzeTask.setDescription("由分析师生成结构化分析报告");
        analyzeTask.setRequiresConfirmation(true);
        analyzeTask.setSkillHints(List.of("GeoProcessSkill"));
        TaskPlan plan = new TaskPlan();
        plan.setTasks(List.of(analyzeTask));
        plan.setCurrentIndex(0);
        plan.setAwaitingConfirmation(true);
        session.setTaskPlan(plan);

        AnalysisReport report = new AnalysisReport();
        report.setOverallScore(88);
        report.setRawResult("ok");
        SkillExecutionContext executionContext = new SkillExecutionContext();
        executionContext.setSelectedSkills(List.of("GeoProcessSkill", "CaseTemplateSkill"));
        executionContext.setRolePrompt("你是专业的 GEO 分析师");
        executionContext.setRagHint("命中模板");
        StepReflection reflection = new StepReflection();
        reflection.setTaskType("ANALYZE");

        when(sessionService.getOrCreate("s1")).thenReturn(session);
        when(productInfoParser.hasBasicInfo(info)).thenReturn(true);
        when(skillOrchestrationService.forAnalyze(info)).thenReturn(executionContext);
        when(analyzerService.analyze("s1", info)).thenReturn(report);
        when(competitorService.analyze("s1", info)).thenReturn(new CompetitorAnalysis());
        when(stepReflectionService.reflect(eq(session), eq(analyzeTask), anyString()))
                .thenReturn(reflection);

        ChatRequestDTO request = new ChatRequestDTO();
        request.setSessionId("s1");
        request.setMessage("/confirm");
        ChatResponseDTO response = geoControllerService.chat(request);

        assertThat(response.getMessage()).contains("已使用技能");
        assertThat(session.getLatestSkillContext()).isSameAs(executionContext);
        assertThat(session.getTaskPlan().isAwaitingConfirmation()).isFalse();

        InOrder inOrder = inOrder(skillOrchestrationService, analyzerService);
        inOrder.verify(skillOrchestrationService).forAnalyze(info);
        inOrder.verify(analyzerService).analyze("s1", info);
        verify(sessionService).save(session);
    }
}
