package com.geo.agent.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class AnalyzeRequestDTO {

    @NotBlank(message = "sessionId must not be blank")
    private String sessionId;
    private String tenantId;
    private String projectId;

    @NotNull(message = "product must not be null")
    @Valid
    private ProductInfoDTO product;

    private String content;

    @Data
    public static class ProductInfoDTO {
        @NotBlank(message = "name must not be blank")
        private String name;

        @NotBlank(message = "category must not be blank")
        private String category;

        @NotBlank(message = "positioning must not be blank")
        private String positioning;

        @NotBlank(message = "targetUsers must not be blank")
        private String targetUsers;

        @NotBlank(message = "content must not be blank")
        private String content;
    }
}
