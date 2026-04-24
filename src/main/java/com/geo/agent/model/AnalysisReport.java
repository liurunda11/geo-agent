package com.geo.agent.model;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.Data;

/**
 * 内容分析报告模型。
 *
 * 职责：
 * - 统一承载一次 GEO 分析的结构化产物。
 * 输入：
 * - 来自分析服务的评分、问题、建议、竞品结果和优化结果。
 * 输出：
 * - 提供给控制层、前端和导出流程的标准报告对象。
 * 边界：
 * - 仅负责数据承载，不包含业务计算和流程控制逻辑。
 */
@Data
public class AnalysisReport {
    private String sessionId;
    private ProductInfo productInfo;
    private ContentAnalysis contentAnalysis;
    private int overallScore;
    private List<DimensionScore> dimensions = new ArrayList<>();
    private List<String> keyProblems = new ArrayList<>();
    private List<String> quickWins = new ArrayList<>();
    private CompetitorAnalysis competitorAnalysis;
    private Recommendation recommendation;
    /**
     * 报告结构版本：方便后续通过提示词/skill 演进字段而不破坏前端解析。
     */
    private String reportVersion = "v2";
    /**
     * 面向业务方的一段式结论，可被提示词直接替换。
     */
    private String executiveSummary;
    /**
     * 细分诊断列表：每条包含问题、影响与优先级。
     */
    private List<DiagnosisItem> diagnosis = new ArrayList<>();
    /**
     * 分阶段动作清单：支持短期/中期/长期扩展。
     */
    private List<ActionPlanItem> actionPlan = new ArrayList<>();
    /**
     * 业务目标：用于把技术分析转换为客户可理解的结果目标。
     */
    private List<BusinessGoalItem> businessGoals = new ArrayList<>();
    /**
     * 优先级矩阵：便于优化师按影响与投入排期。
     */
    private List<PriorityItem> priorityMatrix = new ArrayList<>();
    /**
     * 工作计划：面向交付执行的任务清单。
     */
    private List<ExecutionTaskItem> executionPlan = new ArrayList<>();
    private String weeklyReviewSummary;
    /**
     * 可扩展区：预留给后续提示词和 skill 注入定制 section。
     */
    private Map<String, Object> extensions = new LinkedHashMap<>();
    private String rawResult;

    /**
     * 维度评分子模型。
     *
     * 职责：
     * - 描述单个分析维度的分数、问题和改进建议。
     * 输入：
     * - 分析服务在维度计算阶段生成的结构化项。
     * 输出：
     * - 支持结果页和迭代优化阶段按维度读取。
     * 边界：
     * - 不定义维度计算规则，只承载维度结果。
     */
    @Data
    public static class DimensionScore {
        private String name;
        private int score;
        private String issue;
        private List<String> problemList = new ArrayList<>();
        private List<String> suggestions = new ArrayList<>();
    }

    @Data
    public static class DiagnosisItem {
        private String title;
        private String impact;
        private String evidence;
        private String priority;
        /**
         * 0-1 置信度，便于工作台按可信度排序展示。
         */
        private double confidenceScore;
        /**
         * 证据来源类型（RULE/PLATFORM_PROFILE/CASE_TEMPLATE 等）。
         */
        private String sourceType;
        /**
         * 适用边界，避免将建议错误套用到不匹配场景。
         */
        private String applyScope;
    }

    @Data
    public static class ActionPlanItem {
        private String stage;
        private String objective;
        private List<String> actions = new ArrayList<>();
        private String expectedOutcome;
    }

    @Data
    public static class BusinessGoalItem {
        private String goal;
        private String metric;
        private String target;
        private String horizon;
    }

    @Data
    public static class PriorityItem {
        private String initiative;
        private String impact;
        private String effort;
        private String priority;
    }

    @Data
    public static class ExecutionTaskItem {
        private String task;
        private String owner;
        private String dueWindow;
        private String status;
        private String doneDefinition;
        private List<String> reviewNotes = new ArrayList<>();
        private String resultMetric;
        private String blockedReason;
        private String updatedAt;
    }
}
