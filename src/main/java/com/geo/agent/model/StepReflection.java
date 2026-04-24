package com.geo.agent.model;

import lombok.Data;

/**
 * 单步反思记录。
 *
 * 职责：
 * - 记录每个任务步骤执行后的结构化复盘信息。
 * 输入：
 * - 会话状态、当前任务和助手输出摘要。
 * 输出：
 * - 供后续统计与策略迭代使用的反思对象。
 * 边界：
 * - 仅保存轻量元数据，不做复杂评估计算。
 */
@Data
public class StepReflection {
    private String taskType;
    private String phase;
    private int historySize;
    private String outcomePreview;
    private long timestamp;
}
