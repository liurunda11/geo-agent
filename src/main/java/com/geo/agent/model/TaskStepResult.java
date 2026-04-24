package com.geo.agent.model;

/**
 * 单步任务执行结果。
 *
 * 职责：
 * - 区分是否需要推进计划游标（成功完成 vs 插入回退任务后停留）。
 * 输入：
 * - 由编排层各执行步骤返回。
 * 输出：
 * - message 供用户展示，advancePlan 决定是否 currentIndex++。
 * 边界：
 * - 不包含业务状态机，仅表达本步结果。
 */
public record TaskStepResult(String message, boolean advancePlan) {

    public static TaskStepResult ok(String message) {
        return new TaskStepResult(message, true);
    }

    public static TaskStepResult hold(String message) {
        return new TaskStepResult(message, false);
    }
}
