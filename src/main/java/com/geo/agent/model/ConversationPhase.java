package com.geo.agent.model;

/**
 * 会话阶段枚举。
 *
 * 职责：
 * - 定义 GEO 对话流程的标准阶段集合。
 * 输入：
 * - 由控制层与会话状态机引用。
 * 输出：
 * - 用于驱动流程分支判断的阶段值。
 * 边界：
 * - 仅定义常量，不包含阶段转换规则。
 */
public enum ConversationPhase {
    COLLECTING_INFO,
    ANALYZING,
    SHOWING_RESULTS,
    ITERATING,
    COMPLETED
}
