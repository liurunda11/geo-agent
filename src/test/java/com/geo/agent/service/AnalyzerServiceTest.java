package com.geo.agent.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.when;

import com.geo.agent.model.AnalysisReport;
import com.geo.agent.model.ConversationSession;
import com.geo.agent.model.ProductInfo;
import com.geo.agent.prompt.PromptTemplates;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class AnalyzerServiceTest {

    @Mock
    private PromptTemplates promptTemplates;
    @Mock
    private ConversationSessionService sessionService;
    @Mock
    private PlatformIntelligenceService platformIntelligenceService;
    @Mock
    private CacheService cacheService;
    @Mock
    private ConfigPersistenceQueryService configPersistenceQueryService;

    @InjectMocks
    private AnalyzerService analyzerService;

    private ProductInfo product;

    @BeforeEach
    void setUp() {
        product = new ProductInfo();
        product.setName("测试产品");
        product.setCategory("教育");
        product.setPositioning("AI学习");
        product.setTargetUsers("学生");
        lenient().when(promptTemplates.analysisPrompt(any(ProductInfo.class), anyString(), anyString())).thenReturn("prompt");
        lenient().when(sessionService.getOrCreate(anyString())).thenReturn(new ConversationSession());
        lenient().when(platformIntelligenceService.buildProfilesForReport(anyString())).thenReturn(List.of(Map.of("platform", "ChatGPT")));
        lenient().when(platformIntelligenceService.buildGovernanceSummary()).thenReturn(Map.of(
                "citedTemplateEntries", List.of(Map.of("platform", "ChatGPT")),
                "pendingRevalidationQueue", List.of()));
        lenient().when(configPersistenceQueryService.findActiveFrameworkTemplate(anyString())).thenReturn(java.util.Optional.empty());
        lenient().when(cacheService.queryCachedFramework(anyString(), anyString())).thenReturn("运营模板v1");
    }

    @Test
    void testAnalyze_basicContent() {
        product.setContent("如何使用该产品？Q: 功能 A: 支持。## 总结 来源 数据 产品 场景 案例");

        AnalysisReport report = analyzerService.analyze("s1", product);

        assertThat(report).isNotNull();
        assertThat(report.getDimensions()).hasSize(5);
        assertThat(report.getOverallScore()).isBetween(0, 100);
        assertThat(report.getContentAnalysis().getQaMatch()).isGreaterThan(30);
        assertThat(report.getContentAnalysis().getStructure()).isGreaterThan(30);
        assertThat(report.getExecutiveSummary()).isNotBlank();
        assertThat(report.getDiagnosis()).hasSize(5);
        assertThat(report.getActionPlan()).hasSize(3);
        assertThat(report.getBusinessGoals()).hasSize(3);
        assertThat(report.getPriorityMatrix()).hasSize(3);
        assertThat(report.getExecutionPlan()).hasSize(3);
        assertThat(report.getWeeklyReviewSummary()).isNotBlank();
        assertThat(report.getExtensions()).containsKey("futurePromptSlots");
        assertThat(report.getExtensions()).containsKey("platformRecommendationIntelligence");
        assertThat(report.getExtensions()).containsKey("citedTemplateEntries");
        assertThat(report.getExtensions()).containsKey("pendingRevalidationQueue");
        assertThat(report.getExtensions()).containsKey("operatorTemplateReference");
        assertThat(report.getExtensions()).containsKey("clarificationQuestions");
    }

    @Test
    void testAnalyze_emptyContent() {
        product.setContent("");

        AnalysisReport report = analyzerService.analyze("s2", product);

        assertThat(report).isNotNull();
        assertThat(report.getOverallScore()).isEqualTo(34);
        assertThat(report.getContentAnalysis().getQaMatch()).isEqualTo(30);
        assertThat(report.getContentAnalysis().getStructure()).isEqualTo(30);
        assertThat(report.getContentAnalysis().getSemantic()).isEqualTo(50);
    }

    @Test
    void testAnalyze_longContent() {
        product.setContent("A".repeat(1200));

        AnalysisReport report = analyzerService.analyze("s3", product);

        assertThat(report).isNotNull();
        assertThat(report.getContentAnalysis().getSemantic()).isEqualTo(88);
        assertThat(report.getRawResult()).contains("overallScore");
        assertThat(report.getRawResult()).contains("reportVersion");
    }

    @Test
    void testAnalyze_shouldProduceQuestionsWhenTemplateMissing() {
        when(cacheService.queryCachedFramework(anyString(), anyString())).thenReturn(null);
        product.setContent("short");

        AnalysisReport report = analyzerService.analyze("s4", product);

        @SuppressWarnings("unchecked")
        List<String> questions = (List<String>) report.getExtensions().get("clarificationQuestions");
        assertThat(questions).isNotEmpty();
        assertThat(questions.get(0)).contains("未配置运营分析模板");
    }

    @Test
    void testAnalyze_shouldPreferDatabaseTemplate() {
        when(configPersistenceQueryService.findActiveFrameworkTemplate(anyString()))
                .thenReturn(java.util.Optional.of("db-template"));
        product.setContent("A".repeat(200));

        AnalysisReport report = analyzerService.analyze("s5", product);

        assertThat(report.getExtensions().get("operatorTemplateReference")).isEqualTo("db-template");
    }
}
