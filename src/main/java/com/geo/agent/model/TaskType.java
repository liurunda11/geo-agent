package com.geo.agent.model;

/**
 * 规划任务类型。
 *
 * 职责：
 * - 描述计划中可执行的任务节点。
 * 输入：
 * - 任务规划服务创建。
 * 输出：
 * - 编排服务按类型执行分析、优化或补信息动作。
 * 边界：
 * - 仅定义任务语义，不定义执行细节。
 */
public enum TaskType {
    ASK_INFO,
    ANALYZE,
    OPTIMIZE,
    COMPLETE
}
