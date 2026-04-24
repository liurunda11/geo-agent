package com.geo.agent.dto.request;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.Data;

@Data
public class UpdateExecutionTaskDTO {

    @NotNull(message = "taskIndex must not be null")
    @Min(value = 0, message = "taskIndex must be >= 0")
    private Integer taskIndex;

    @NotBlank(message = "status must not be blank")
    private String status;

    /**
     * 可选会话版本（乐观锁）。不传则按兼容模式执行更新。
     */
    private Long sessionVersion;

    private String reviewNote;
    private String owner;
    private String dueWindow;
    private String resultMetric;
    private String blockedReason;
}
