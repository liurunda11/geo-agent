package com.geo.agent.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.List;
import lombok.Data;

@Data
public class OptimizeRequestDTO {

    @NotBlank(message = "sessionId must not be blank")
    private String sessionId;
    private String tenantId;
    private String projectId;

    @NotNull(message = "report must not be null")
    @Valid
    private ReportSnapshotDTO report;

    @NotNull(message = "platforms must not be null")
    @NotEmpty(message = "platforms must not be empty")
    private List<String> platforms = Arrays.asList(
            "Perplexity", "ChatGPT", "Claude", "百度", "小红书", "微信");

    @Data
    public static class ReportSnapshotDTO {
        @Min(value = 0, message = "overallScore must be >= 0")
        @Max(value = 100, message = "overallScore must be <= 100")
        private int overallScore;

        @NotNull(message = "keyProblems must not be null")
        private List<String> keyProblems = new ArrayList<>();

        @NotNull(message = "quickWins must not be null")
        private List<String> quickWins = new ArrayList<>();
    }
}
