package com.geo.agent.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChatRequestDTO {
    private String sessionId;
    private String tenantId;
    private String projectId;

    @NotBlank(message = "message must not be blank")
    private String message;
}
