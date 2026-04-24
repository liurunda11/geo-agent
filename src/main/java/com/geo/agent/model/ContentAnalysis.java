package com.geo.agent.model;

import lombok.Data;

/**
 * 内容评分模型。
 *
 * 职责：
 * - 承载 GEO 五维度评分结果。
 * 输入：
 * - 分析服务的维度评分计算结果。
 * 输出：
 * - 可用于总分计算与前端图表展示的评分对象。
 * 边界：
 * - 不包含问题清单与建议内容。
 */
@Data
public class ContentAnalysis {
    private int qaMatch;
    private int structure;
    private int authority;
    private int entity;
    private int semantic;
}
