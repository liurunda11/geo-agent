package com.geo.agent.model;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

/**
 * 竞品分析模型。
 *
 * 职责：
 * - 承载竞品优劣势、差距与超越策略结果。
 * 输入：
 * - 竞品分析服务输出的结构化条目。
 * 输出：
 * - 供报告展示、优化阶段和导出流程复用的数据对象。
 * 边界：
 * - 仅承载结果，不实现竞品比较逻辑。
 */
@Data
public class CompetitorAnalysis {
    private List<String> competitorStrengths = new ArrayList<>();
    private List<String> competitorWeaknesses = new ArrayList<>();
    private List<String> contentStructureGaps = new ArrayList<>();
    private List<String> qaCoverageGaps = new ArrayList<>();
    private List<String> citationGaps = new ArrayList<>();
    private List<String> differentiationOpportunities = new ArrayList<>();
    private List<String> surpassStrategies = new ArrayList<>();
    private String rawResult;
}
