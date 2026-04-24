package com.geo.agent.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

@Data
public class ChatActionRequestDTO {
    private String sessionId;

    @NotBlank(message = "action must not be blank")
    private String action;
}
