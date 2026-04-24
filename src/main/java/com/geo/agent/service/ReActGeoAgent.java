package com.geo.agent.service;

import com.geo.agent.model.AnalysisReport;
import com.geo.agent.model.ProductInfo;
import com.geo.agent.model.Recommendation;
import com.geo.agent.model.CompetitorAnalysis;
import dev.langchain4j.agent.tool.Tool;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
/**
 * ReAct 工具集合。
 *
 * 职责：
 * - 以 Tool 形式暴露分析、竞品与优化能力给 Agent。
 * 输入：
 * - 产品字段、会话信息与目标平台。
 * 输出：
 * - 可直接回复给用户的格式化文本结果。
 * 边界：
 * - 不处理 HTTP 请求，不维护会话阶段状态。
 */
public class ReActGeoAgent {

    private final AnalyzerService analyzerService;
    private final CompetitorService competitorService;
    private final OptimizerService optimizerService;

    public ReActGeoAgent(AnalyzerService analyzerService,
                         CompetitorService competitorService,
                         OptimizerService optimizerService) {
        this.analyzerService = analyzerService;
        this.competitorService = competitorService;
        this.optimizerService = optimizerService;
    }

    /**
     * 职责：执行内容分析并格式化输出摘要。
     * 输入：sessionId 与产品字段。
     * 输出：分析报告文本。
     * 边界：不返回原始模型结构体。
     */
    @Tool("分析产品内容的GEO优化程度，返回5维度评分、关键问题和快速优化建议")
    public String analyzeContent(String sessionId, String productName, String category,
                                  String positioning, String targetUsers, String content) {
        ProductInfo product = buildProductInfo(productName, category, positioning, targetUsers, content);

        AnalysisReport report = analyzerService.analyze(sessionId, product);
        return formatAnalysisReport(report);
    }

    /**
     * 职责：执行竞品对比并输出结构化文本。
     * 输入：sessionId 与产品字段。
     * 输出：竞品分析文本。
     * 边界：不持久化报告导出数据。
     */
    @Tool("对比分析竞品的GEO策略，找出差异化机会和超越策略")
    public String analyzeCompetitor(String sessionId, String productName, String category,
                                     String positioning, String targetUsers, String content,
                                     String competitorInfo) {
        ProductInfo product = buildProductInfo(productName, category, positioning, targetUsers, content);

        CompetitorAnalysis analysis = competitorService.analyze(sessionId, product);
        return formatCompetitorAnalysis(analysis);
    }

    /**
     * 职责：生成分平台优化建议文本。
     * 输入：sessionId、产品字段、platforms。
     * 输出：优化建议文本。
     * 边界：不做会话阶段推进。
     */
    @Tool("生成针对特定AI平台的优化建议，包括标题优化、问答改写、分平台适配等")
    public String generateOptimization(String sessionId, String productName, String category,
                                        String positioning, String targetUsers, String content,
                                        List<String> platforms) {
        ProductInfo product = buildProductInfo(productName, category, positioning, targetUsers, content);

        AnalysisReport report = analyzerService.analyze(sessionId, product);
        Recommendation rec = optimizerService.generate(sessionId, report, platforms);
        return formatRecommendation(rec, platforms);
    }

    /**
     * 职责：串联分析 + 竞品 + 优化并生成完整文本。
     * 输入：sessionId、产品字段、platforms。
     * 输出：完整报告文本。
     * 边界：仅用于对话输出，不替代 API 导出流程。
     */
    @Tool("生成完整的GEO报告，包含分析、竞品、优化建议三部分")
    public String generateFullReport(String sessionId, String productName, String category,
                                      String positioning, String targetUsers, String content,
                                      List<String> platforms) {
        ProductInfo product = buildProductInfo(productName, category, positioning, targetUsers, content);

        AnalysisReport report = analyzerService.analyze(sessionId, product);

        CompetitorAnalysis competitor = competitorService.analyze(sessionId, product);
        report.setCompetitorAnalysis(competitor);

        Recommendation recommendation = optimizerService.generate(sessionId, report, platforms);
        report.setRecommendation(recommendation);

        return formatFullReport(report, platforms);
    }

    private String formatAnalysisReport(AnalysisReport report) {
        StringBuilder sb = new StringBuilder();
        sb.append("【GEO分析报告】\n\n");
        sb.append("总分: ").append(report.getOverallScore()).append("/100\n\n");

        if (report.getDimensions() != null) {
            sb.append("【5维度评分】\n");
            for (var dim : report.getDimensions()) {
                sb.append("- ").append(dim.getName()).append(": ").append(dim.getScore()).append("\n");
            }
        }

        if (report.getKeyProblems() != null && !report.getKeyProblems().isEmpty()) {
            sb.append("\n【关键问题】\n");
            for (String problem : report.getKeyProblems()) {
                sb.append("- ").append(problem).append("\n");
            }
        }

        if (report.getQuickWins() != null && !report.getQuickWins().isEmpty()) {
            sb.append("\n【快速优化点】\n");
            for (String win : report.getQuickWins()) {
                sb.append("- ").append(win).append("\n");
            }
        }

        return sb.toString();
    }

    private String formatCompetitorAnalysis(CompetitorAnalysis analysis) {
        StringBuilder sb = new StringBuilder();
        sb.append("【竞品分析】\n\n");

        if (analysis.getCompetitorStrengths() != null) {
            sb.append("【竞品优势】\n");
            for (String s : analysis.getCompetitorStrengths()) {
                sb.append("- ").append(s).append("\n");
            }
        }

        if (analysis.getCompetitorWeaknesses() != null) {
            sb.append("\n【竞品劣势】\n");
            for (String w : analysis.getCompetitorWeaknesses()) {
                sb.append("- ").append(w).append("\n");
            }
        }

        if (analysis.getDifferentiationOpportunities() != null) {
            sb.append("\n【差异化机会】\n");
            for (String o : analysis.getDifferentiationOpportunities()) {
                sb.append("- ").append(o).append("\n");
            }
        }

        if (analysis.getSurpassStrategies() != null) {
            sb.append("\n【超越策略】\n");
            for (String s : analysis.getSurpassStrategies()) {
                sb.append("- ").append(s).append("\n");
            }
        }

        return sb.toString();
    }

    private String formatRecommendation(Recommendation rec, List<String> platforms) {
        StringBuilder sb = new StringBuilder();
        sb.append("【优化建议】\n\n");

        if (rec.getTitleRecommendations() != null) {
            sb.append("【标题优化】\n");
            for (String r : rec.getTitleRecommendations()) {
                sb.append("- ").append(r).append("\n");
            }
        }

        if (rec.getQaRecommendations() != null) {
            sb.append("\n【问答优化】\n");
            for (String r : rec.getQaRecommendations()) {
                sb.append("- ").append(r).append("\n");
            }
        }

        if (rec.getPlatformAdvices() != null) {
            sb.append("\n【分平台建议】\n");
            for (var pa : rec.getPlatformAdvices()) {
                sb.append("\n== ").append(pa.getPlatform()).append(" ==\n");
                if (pa.getActions() != null) {
                    for (String action : pa.getActions()) {
                        sb.append("- ").append(action).append("\n");
                    }
                }
            }
        }

        return sb.toString();
    }

    private String formatFullReport(AnalysisReport report, List<String> platforms) {
        StringBuilder sb = new StringBuilder();
        sb.append("╔══════════════════════════════════════╗\n");
        sb.append("║       GEO 完整分析报告                 ║\n");
        sb.append("╚══════════════════════════════════════╝\n\n");

        sb.append(formatAnalysisReport(report));
        sb.append("\n");
        sb.append(formatRecommendation(report.getRecommendation(), platforms));

        return sb.toString();
    }

    private ProductInfo buildProductInfo(
            String productName, String category, String positioning, String targetUsers, String content) {
        ProductInfo product = new ProductInfo();
        product.setName(productName);
        product.setCategory(category);
        product.setPositioning(positioning);
        product.setTargetUsers(targetUsers);
        product.setContent(content);
        return product;
    }
}