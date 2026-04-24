package com.geo.agent.model;

/**
 * 执行模式。
 *
 * 职责：
 * - 区分每步确认与自动执行两种编排策略。
 * 输入：
 * - 会话初始化默认值，或后续策略切换。
 * 输出：
 * - 编排层依据该值决定是否等待用户确认。
 * 边界：
 * - 不直接触发流程切换，仅提供策略标识。
 */
public enum ExecutionMode {
    GUIDED,
    AUTO
}
