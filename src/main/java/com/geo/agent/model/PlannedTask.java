package com.geo.agent.model;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 计划任务节点。
 *
 * 职责：
 * - 描述单个可执行任务及其确认策略。
 * 输入：
 * - 由任务规划服务创建。
 * 输出：
 * - 编排服务逐步执行。
 * 边界：
 * - 不维护任务执行结果。
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PlannedTask {
    private TaskType type;
    private String description;
    private boolean requiresConfirmation;
    private List<String> skillHints = new ArrayList<>();
}
