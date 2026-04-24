package com.geo.agent.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.geo.agent.model.AnalysisReport;
import com.geo.agent.model.ConversationSession;
import com.geo.agent.model.Recommendation;
import com.geo.agent.prompt.PromptTemplates;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OptimizerServiceTest {

    @Mock
    private PromptTemplates promptTemplates;
    @Mock
    private ConversationSessionService sessionService;

    @InjectMocks
    private OptimizerService optimizerService;

    private AnalysisReport report;

    @BeforeEach
    void setUp() {
        report = new AnalysisReport();
        report.setSessionId("s1");
        report.setOverallScore(75);
        report.setKeyProblems(List.of("k1"));
        report.setQuickWins(List.of("q1"));
        when(promptTemplates.optimizePrompt(any(AnalysisReport.class), any())).thenReturn("prompt");
        when(sessionService.getOrCreate(anyString())).thenReturn(new ConversationSession());
    }

    @Test
    void testGenerate_basic() {
        Recommendation recommendation = optimizerService.generate("s1", report, null);

        assertThat(recommendation).isNotNull();
        assertThat(recommendation.getSummary()).isNotBlank();
        assertThat(recommendation.getTitleRecommendations()).isNotEmpty();
        assertThat(recommendation.getPlatformAdvices()).hasSize(6);
    }

    @Test
    void testGenerate_withPlatforms() {
        Recommendation recommendation = optimizerService.generate("s2", report, List.of("ChatGPT", "Claude"));

        assertThat(recommendation.getPlatformAdvices()).hasSize(2);
        assertThat(recommendation.getPlatformAdvices())
                .extracting(Recommendation.PlatformAdvice::getPlatform)
                .containsExactly("ChatGPT", "Claude");
    }
}
