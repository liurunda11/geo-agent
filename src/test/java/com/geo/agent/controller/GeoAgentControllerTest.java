package com.geo.agent.controller;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.geo.agent.dto.response.ChatResponseDTO;
import com.geo.agent.dto.response.SessionResponseDTO;
import com.geo.agent.model.AnalysisReport;
import com.geo.agent.model.Recommendation;
import com.geo.agent.service.DocumentExtractService;
import com.geo.agent.service.FlowMetricsService;
import com.geo.agent.service.GeoControllerService;
import com.geo.agent.service.TelemetryEventService;
import java.util.Map;
import java.util.Optional;
import java.util.Objects;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(controllers = GeoAgentController.class)
class GeoAgentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private GeoControllerService geoControllerService;
    @MockBean
    private DocumentExtractService documentExtractService;
    @MockBean
    private TelemetryEventService telemetryEventService;
    @MockBean
    private FlowMetricsService flowMetricsService;

    @Test
    void optimizeShouldAcceptPureDtoAndReturnRecommendation() throws Exception {
        Recommendation recommendation = new Recommendation();
        recommendation.setSummary("ok");
        when(geoControllerService.optimize(any())).thenReturn(recommendation);

        String body = """
                {
                  "sessionId":"s1",
                  "report":{
                    "overallScore":80,
                    "keyProblems":["k1"],
                    "quickWins":["q1"]
                  },
                  "platforms":["ChatGPT"]
                }
                """;

        mockMvc.perform(post("/api/geo/optimize")
                        .contentType(Objects.requireNonNull(MediaType.APPLICATION_JSON))
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.summary").value("ok"));
    }

    @Test
    void reportShouldReturnNotFoundWhenExportServiceEmpty() throws Exception {
        when(geoControllerService.exportReport("missing")).thenReturn(Optional.empty());
        mockMvc.perform(post("/api/geo/report/missing"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value(404));
    }

    @Test
    void analyzeShouldReturnSuccess() throws Exception {
        AnalysisReport report = new AnalysisReport();
        report.setOverallScore(77);
        when(geoControllerService.analyze(any())).thenReturn(report);

        String body = """
                {
                  "sessionId":"s1",
                  "product":{
                    "name":"n",
                    "category":"c",
                    "positioning":"p",
                    "targetUsers":"u",
                    "content":"content"
                  },
                  "content":"content"
                }
                """;

        mockMvc.perform(post("/api/geo/analyze")
                        .contentType(Objects.requireNonNull(MediaType.APPLICATION_JSON))
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.overallScore").value(77));
    }

    @Test
    void chatShouldReturnSuccess() throws Exception {
        when(geoControllerService.chat(any())).thenReturn(new ChatResponseDTO("s1", "ok"));
        String body = """
                {"sessionId":"s1","message":"hello"}
                """;
        mockMvc.perform(post("/api/geo/chat")
                        .contentType(Objects.requireNonNull(MediaType.APPLICATION_JSON))
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.message").value("ok"));
    }

    @Test
    void chatActionShouldReturnSuccess() throws Exception {
        when(geoControllerService.chatAction(any())).thenReturn(new ChatResponseDTO("s1", "confirmed"));
        String body = """
                {"sessionId":"s1","action":"CONFIRM"}
                """;
        mockMvc.perform(post("/api/geo/chat/action")
                        .contentType(Objects.requireNonNull(MediaType.APPLICATION_JSON))
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.message").value("confirmed"));
    }

    @Test
    void extractDocumentShouldReturnParsedText() throws Exception {
        when(documentExtractService.extract(any()))
                .thenReturn(Map.of("fileName", "a.pdf", "content", "parsed text", "charCount", 11, "truncated", false));
        MockMultipartFile file =
                new MockMultipartFile("file", "a.pdf", "application/pdf", "fake-pdf".getBytes());

        mockMvc.perform(multipart("/api/geo/document/extract").file(file))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.fileName").value("a.pdf"))
                .andExpect(jsonPath("$.data.content").value("parsed text"));
    }

    @Test
    void updateExecutionTaskShouldReturnReport() throws Exception {
        AnalysisReport report = new AnalysisReport();
        report.setOverallScore(80);
        when(geoControllerService.updateExecutionTask(any(), any()))
                .thenReturn(GeoControllerService.UpdateExecutionTaskResult.updated(report, 2L));

        String body = """
                {
                  "taskIndex":0,
                  "status":"IN_PROGRESS",
                  "reviewNote":"本周已完成素材梳理",
                  "resultMetric":"命中率+8%",
                  "blockedReason":""
                }
                """;

        mockMvc.perform(post("/api/geo/report/s1/task")
                        .contentType(Objects.requireNonNull(MediaType.APPLICATION_JSON))
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.overallScore").value(80));
    }

    @Test
    void updateExecutionTaskShouldReturnConflict() throws Exception {
        when(geoControllerService.updateExecutionTask(any(), any()))
                .thenReturn(GeoControllerService.UpdateExecutionTaskResult.conflict(9L));

        String body = """
                {
                  "taskIndex":0,
                  "status":"IN_PROGRESS",
                  "sessionVersion":1
                }
                """;

        mockMvc.perform(post("/api/geo/report/s1/task")
                        .contentType(Objects.requireNonNull(MediaType.APPLICATION_JSON))
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value(409));
    }

    @Test
    void telemetryTrackShouldReturnSuccess() throws Exception {
        String body = """
                {
                  "eventName":"analysis_generated",
                  "timestamp":"2026-01-01T00:00:00Z",
                  "payload":{"sessionId":"s1"}
                }
                """;
        mockMvc.perform(post("/api/geo/metrics/events")
                        .contentType(Objects.requireNonNull(MediaType.APPLICATION_JSON))
                        .content(body))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0));
    }

    @Test
    void telemetrySnapshotShouldReturnSuccess() throws Exception {
        when(telemetryEventService.snapshot()).thenReturn(Map.of("counts", Map.of("analysis_generated", 1L)));
        mockMvc.perform(get("/api/geo/metrics/events"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.counts.analysis_generated").value(1));
    }

    @Test
    void sessionStateMachineShouldReturnSuccess() throws Exception {
        SessionResponseDTO session = new SessionResponseDTO();
        session.setSessionId("s1");
        when(geoControllerService.getSession("s1")).thenReturn(session);
        mockMvc.perform(get("/api/geo/session/s1/state-machine"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.sessionId").value("s1"));
    }

    @Test
    void kpiSnapshotShouldReturnSuccess() throws Exception {
        when(flowMetricsService.snapshot()).thenReturn(Map.of("plansCreated", 2L));
        when(telemetryEventService.kpiSnapshot()).thenReturn(Map.of("resultCounts", Map.of("SUCCESS", 3L)));
        mockMvc.perform(get("/api/geo/metrics/kpi"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(0))
                .andExpect(jsonPath("$.data.flow.plansCreated").value(2))
                .andExpect(jsonPath("$.data.telemetry.resultCounts.SUCCESS").value(3));
    }
}
