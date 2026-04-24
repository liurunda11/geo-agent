package com.geo.agent.model;

/**
 * 用户意图类型。
 *
 * 职责：
 * - 定义对话入口的主要业务意图分类。
 * 输入：
 * - 由意图分析服务输出。
 * 输出：
 * - 供任务规划服务路由到对应执行任务。
 * 边界：
 * - 仅定义类型，不包含分类算法。
 */
public enum IntentType {
    COLLECT_INFO,
    ANALYZE,
    OPTIMIZE,
    COMPLETE,
    UNKNOWN
}
