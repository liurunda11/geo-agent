package com.geo.agent.dto.request;

import jakarta.validation.constraints.NotBlank;
import java.util.Map;
import lombok.Data;

@Data
public class TelemetryEventRequestDTO {
    @NotBlank(message = "eventName must not be blank")
    private String eventName;

    private String timestamp;
    private Map<String, Object> payload;
}
