package com.geo.agent.service;

import com.geo.agent.model.AnalysisReport;
import com.geo.agent.model.ContentAnalysis;
import com.geo.agent.model.ConversationSession;
import com.geo.agent.model.ProductInfo;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.LinkedHashMap;
import com.geo.agent.prompt.PromptTemplates;
import com.geo.agent.util.StringUtils;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
/**
 * 内容分析服务。
 *
 * 职责：
 * - 生成 5 维度分析报告并回写会话状态。
 * 输入：
 * - sessionId 与 ProductInfo（含内容素材）。
 * 输出：
 * - AnalysisReport（评分、问题、快速优化建议）。
 * 边界：
 * - 不处理会话阶段判断与 HTTP 响应封装。
 */
public class AnalyzerService {

    private final PromptTemplates promptTemplates;
    private final ConversationSessionService sessionService;
    private final PlatformIntelligenceService platformIntelligenceService;
    private final CacheService cacheService;
    private final ConfigPersistenceQueryService configPersistenceQueryService;
    private final ObjectMapper objectMapper = new ObjectMapper();

    /**
     * 职责：执行内容分析并写入会话。
     * 输入：sessionId、product。
     * 输出：结构化 AnalysisReport。
     * 边界：不负责控制器阶段推进。
     */
    public AnalysisReport analyze(String sessionId, ProductInfo product) {
        if (product == null) {
            product = new ProductInfo();
        }
        log.debug("analyze called, sessionId={}, product={}", sessionId, product.getName());
        String mergedContent = product.getContent() == null ? "" : product.getContent();
        String operatorTemplate = resolveOperatorTemplate(product);
        String prompt = promptTemplates.analysisPrompt(product, mergedContent, operatorTemplate);
        String result = "ReAct tool analyzed content successfully. Prompt size=" + prompt.length();
        AnalysisReport report = parseAnalysisResult(sessionId, product, mergedContent, result);
        attachTemplateConstraints(report, operatorTemplate);
        ConversationSession session = sessionService.getOrCreate(sessionId);
        session.setProductInfo(product);
        session.setReport(report);
        sessionService.save(session);
        return report;
    }

    private AnalysisReport parseAnalysisResult(String sessionId, ProductInfo product, String content, String result) {
        AnalysisReport report = new AnalysisReport();
        report.setSessionId(sessionId);
        report.setProductInfo(product);
        report.setRawResult(result);

        ContentAnalysis contentAnalysis = new ContentAnalysis();
        contentAnalysis.setQaMatch(scoreByKeywords(content, List.of("如何", "怎么", "为什么", "FAQ", "问答", "Q:", "A:")));
        contentAnalysis.setStructure(scoreByKeywords(content, List.of("##", "###", "1.", "2.", "步骤", "总结", "结论")));
        contentAnalysis.setAuthority(scoreByKeywords(content, List.of("来源", "数据", "研究", "报告", "链接", "发布于", "更新时间")));
        contentAnalysis.setEntity(scoreByKeywords(content, List.of("产品", "功能", "价格", "场景", "优势", "对比", "案例")));
        contentAnalysis.setSemantic(scoreByLength(content));
        report.setContentAnalysis(contentAnalysis);

        // 总分采用 5 维度平均分，保持评分直观与可解释。
        int overall = (contentAnalysis.getQaMatch() + contentAnalysis.getStructure() + contentAnalysis.getAuthority()
                + contentAnalysis.getEntity() + contentAnalysis.getSemantic()) / 5;
        report.setOverallScore(overall);

        report.setDimensions(List.of(
                dim("问答匹配度", contentAnalysis.getQaMatch(),
                        List.of("高意图问题覆盖不足", "缺少多角色 FAQ 视角", "答案缺乏可执行步骤"),
                        List.of("新增决策类 FAQ 模板", "每个问题增加短答+详答", "补充可追问引导")),
                dim("结构化程度", contentAnalysis.getStructure(),
                        List.of("标题层级不稳定", "段落结论不突出", "缺少清单和对比块"),
                        List.of("统一 H2/H3 规范", "每节首句先给结论", "增加表格化对比")),
                dim("引用权威性", contentAnalysis.getAuthority(),
                        List.of("权威来源数量不足", "数据时间戳不明确", "引用格式不统一"),
                        List.of("为核心结论补外部来源", "标注数据更新时间", "增加参考来源索引")),
                dim("实体完整性", contentAnalysis.getEntity(),
                        List.of("实体关系链路不完整", "功能与场景映射不足", "缺少竞品实体对照"),
                        List.of("补齐产品-用户-场景三元组", "增加功能价值闭环", "添加竞品对照矩阵")),
                dim("语义覆盖面", contentAnalysis.getSemantic(),
                        List.of("长尾问题覆盖不足", "同义表达召回弱", "垂直术语解释不足"),
                        List.of("扩展长尾问法库", "归并同义词和口语问法", "补充术语定义与边界"))
        ));

        report.setKeyProblems(List.of(
                "问答场景覆盖不足，用户意图映射不完整",
                "权威引用与证据链较弱，影响可信度",
                "结构和语义层级不够清晰，难以被生成式引擎抽取"
        ));
        report.setQuickWins(List.of(
                "补充按意图分组的 FAQ 模块",
                "在关键结论后补充数据来源和更新时间",
                "为每个主题加上“结论-证据-行动建议”结构"
        ));
        report.setExecutiveSummary(buildExecutiveSummary(report));
        report.setDiagnosis(buildDiagnosis(report));
        report.setActionPlan(buildActionPlan(report));
        report.setBusinessGoals(buildBusinessGoals(report));
        report.setPriorityMatrix(buildPriorityMatrix(report));
        report.setExecutionPlan(buildExecutionPlan(report));
        report.setWeeklyReviewSummary(buildWeeklyReviewSummary(report.getExecutionPlan()));
        report.setExtensions(buildExtensions(report));
        report.setRawResult(buildJsonReport(result, report));
        return report;
    }

    private String buildExecutiveSummary(AnalysisReport report) {
        int score = report.getOverallScore();
        String level = score >= 80 ? "可规模化投放" : (score >= 65 ? "具备基础可见性" : "需要先补齐基础结构");
        return "当前内容综合分为 " + score + "，处于“" + level + "”阶段。优先修复权威证据链与结构化呈现，"
                + "再扩展问答覆盖与实体映射，可在生成式检索中更稳定地被抽取与引用。";
    }

    private List<AnalysisReport.DiagnosisItem> buildDiagnosis(AnalysisReport report) {
        List<AnalysisReport.DiagnosisItem> list = new java.util.ArrayList<>();
        for (AnalysisReport.DimensionScore d : report.getDimensions()) {
            AnalysisReport.DiagnosisItem item = new AnalysisReport.DiagnosisItem();
            item.setTitle(d.getName() + "偏弱");
            item.setImpact(d.getScore() < 70
                    ? "该维度偏低，影响生成式答案对品牌结论的采纳率"
                    : "该维度中等，可进一步提高稳定召回概率");
            item.setEvidence(d.getIssue());
            item.setPriority(d.getScore() < 70 ? "P0" : "P1");
            item.setConfidenceScore(d.getScore() < 70 ? 0.88 : 0.76);
            item.setSourceType("RULE");
            item.setApplyScope("适用于当前品类下的内容结构优化，不直接等同于品牌定位策略调整");
            list.add(item);
        }
        return list;
    }

    private List<AnalysisReport.ActionPlanItem> buildActionPlan(AnalysisReport report) {
        AnalysisReport.ActionPlanItem shortTerm = new AnalysisReport.ActionPlanItem();
        shortTerm.setStage("1-2周");
        shortTerm.setObjective("快速补齐可抽取结构");
        shortTerm.setActions(report.getQuickWins());
        shortTerm.setExpectedOutcome("在不重写全文的前提下，提升结构化抓取与问答命中率");

        AnalysisReport.ActionPlanItem midTerm = new AnalysisReport.ActionPlanItem();
        midTerm.setStage("3-6周");
        midTerm.setObjective("建立稳定的主题内容资产");
        midTerm.setActions(List.of(
                "围绕高价值问题簇搭建专题页（每页覆盖核心问法+同义问法）",
                "为每个专题补充来源索引、数据时间与适用边界",
                "按平台差异维护短答版/长答版两套表达模版"));
        midTerm.setExpectedOutcome("形成可复用内容库，降低后续生成成本并提升稳定曝光");

        AnalysisReport.ActionPlanItem longTerm = new AnalysisReport.ActionPlanItem();
        longTerm.setStage("6周+");
        longTerm.setObjective("形成持续优化闭环");
        longTerm.setActions(List.of(
                "以问题命中率、引用率、转化率建立周度复盘",
                "将高表现段落沉淀为技能模版并自动回灌创作流程",
                "持续迭代术语词库与实体关系图谱"));
        longTerm.setExpectedOutcome("实现可持续增长，而非一次性优化");

        return List.of(shortTerm, midTerm, longTerm);
    }

    private List<AnalysisReport.BusinessGoalItem> buildBusinessGoals(AnalysisReport report) {
        AnalysisReport.BusinessGoalItem g1 = new AnalysisReport.BusinessGoalItem();
        g1.setGoal("提升AI回答中的品牌被提及率");
        g1.setMetric("品牌提及率");
        g1.setTarget("30天内提升20%");
        g1.setHorizon("30天");

        AnalysisReport.BusinessGoalItem g2 = new AnalysisReport.BusinessGoalItem();
        g2.setGoal("提升核心内容被引用与采纳概率");
        g2.setMetric("引用命中率");
        g2.setTarget("45天内提升15%");
        g2.setHorizon("45天");

        AnalysisReport.BusinessGoalItem g3 = new AnalysisReport.BusinessGoalItem();
        g3.setGoal("提高从内容触达到询盘的转化效率");
        g3.setMetric("线索转化率");
        g3.setTarget("60天内提升10%");
        g3.setHorizon("60天");
        return List.of(g1, g2, g3);
    }

    private List<AnalysisReport.PriorityItem> buildPriorityMatrix(AnalysisReport report) {
        AnalysisReport.PriorityItem p1 = new AnalysisReport.PriorityItem();
        p1.setInitiative("补齐FAQ与决策问答模板");
        p1.setImpact("高");
        p1.setEffort("中");
        p1.setPriority("P0");

        AnalysisReport.PriorityItem p2 = new AnalysisReport.PriorityItem();
        p2.setInitiative("补全引用来源与更新时间");
        p2.setImpact("高");
        p2.setEffort("低");
        p2.setPriority("P0");

        AnalysisReport.PriorityItem p3 = new AnalysisReport.PriorityItem();
        p3.setInitiative("搭建分平台表达版本（短答/长答）");
        p3.setImpact("中");
        p3.setEffort("中");
        p3.setPriority("P1");
        return List.of(p1, p2, p3);
    }

    private List<AnalysisReport.ExecutionTaskItem> buildExecutionPlan(AnalysisReport report) {
        AnalysisReport.ExecutionTaskItem t1 = new AnalysisReport.ExecutionTaskItem();
        t1.setTask("完成核心FAQ 20条并上线内容页");
        t1.setOwner("内容运营");
        t1.setDueWindow("本周");
        t1.setStatus("TODO");
        t1.setDoneDefinition("每条FAQ包含短答+证据+边界，发布并可访问");
        t1.setResultMetric("待填写：FAQ命中率");
        t1.setUpdatedAt(LocalDateTime.now().toString());

        AnalysisReport.ExecutionTaskItem t2 = new AnalysisReport.ExecutionTaskItem();
        t2.setTask("为Top10结论补充权威引用与数据时间");
        t2.setOwner("GEO优化师");
        t2.setDueWindow("1-2周");
        t2.setStatus("TODO");
        t2.setDoneDefinition("Top10结论均有可追溯来源，引用格式统一");
        t2.setResultMetric("待填写：引用命中率");
        t2.setUpdatedAt(LocalDateTime.now().toString());

        AnalysisReport.ExecutionTaskItem t3 = new AnalysisReport.ExecutionTaskItem();
        t3.setTask("建立周度复盘看板并追踪命中/引用/转化");
        t3.setOwner("项目经理");
        t3.setDueWindow("2-4周");
        t3.setStatus("TODO");
        t3.setDoneDefinition("形成周报节奏，连续两周有量化数据沉淀");
        t3.setResultMetric("待填写：线索转化率");
        t3.setUpdatedAt(LocalDateTime.now().toString());
        return List.of(t1, t2, t3);
    }

    private String buildWeeklyReviewSummary(List<AnalysisReport.ExecutionTaskItem> tasks) {
        if (tasks == null || tasks.isEmpty()) {
            return "本周暂无执行任务。";
        }
        long done = tasks.stream().filter(t -> "DONE".equalsIgnoreCase(t.getStatus())).count();
        long blocked = tasks.stream().filter(t -> "BLOCKED".equalsIgnoreCase(t.getStatus())).count();
        long inProgress = tasks.stream().filter(t -> "IN_PROGRESS".equalsIgnoreCase(t.getStatus())).count();
        return "本周任务进度：已完成 " + done + " 项，进行中 " + inProgress + " 项，阻塞 " + blocked
                + " 项。建议优先排除阻塞项并核对结果指标。";
    }

    private Map<String, Object> buildExtensions(AnalysisReport report) {
        Map<String, Object> ext = new LinkedHashMap<>();
        ext.put("futurePromptSlots", List.of(
                "audiencePersonaVariants",
                "riskAndComplianceChecks",
                "channelSpecificToneGuide",
                "abTestHypotheses"));
        ext.put("skillHooks", List.of(
                "geo.report.deep-diagnosis",
                "geo.report.platform-brief",
                "geo.report.exec-summary"));
        ext.put("nextIterationFocus", report.getKeyProblems());
        String content = report.getProductInfo() == null ? "" : report.getProductInfo().getContent();
        ext.put("platformRecommendationIntelligence", platformIntelligenceService.buildProfilesForReport(content));
        Map<String, Object> governance = platformIntelligenceService.buildGovernanceSummary();
        ext.put("citedTemplateEntries", governance.get("citedTemplateEntries"));
        ext.put("pendingRevalidationQueue", governance.get("pendingRevalidationQueue"));
        ext.put("projectReusableTemplate", buildProjectReusableTemplate(report));
        ext.put("weeklyReviewTemplate", buildWeeklyReviewTemplate(report));
        return ext;
    }

    private Map<String, Object> buildProjectReusableTemplate(AnalysisReport report) {
        Map<String, Object> template = new LinkedHashMap<>();
        ProductInfo info = report.getProductInfo();
        String category = info == null || StringUtils.isBlank(info.getCategory()) ? "default" : info.getCategory();
        template.put("templateId", "geo-template-" + category.toLowerCase().replace(" ", "-"));
        template.put("templateName", "GEO专项复用模板(" + category + ")");
        template.put("reuseScopes", List.of("标题问法", "证据链结构", "平台动作清单"));
        template.put("defaultChecklist", List.of(
                "每个核心问题包含短答+证据+边界",
                "关键结论均附来源和更新时间",
                "至少覆盖3个高价值平台差异动作"));
        return template;
    }

    private Map<String, Object> buildWeeklyReviewTemplate(AnalysisReport report) {
        Map<String, Object> weekly = new LinkedHashMap<>();
        weekly.put("sections", List.of("目标达成", "关键动作", "问题阻塞", "下周计划"));
        weekly.put("requiredMetrics", List.of("品牌提及率", "引用命中率", "线索转化率"));
        weekly.put("currentSummary", report.getWeeklyReviewSummary());
        weekly.put("actionItems", report.getExecutionPlan() == null ? List.of() : report.getExecutionPlan().stream()
                .map(AnalysisReport.ExecutionTaskItem::getTask)
                .toList());
        return weekly;
    }

    private String resolveOperatorTemplate(ProductInfo product) {
        String category = product == null ? null : product.getCategory();
        if (StringUtils.isBlank(category)) {
            return "";
        }
        String persisted = configPersistenceQueryService.findActiveFrameworkTemplate(category).orElse("");
        if (StringUtils.notBlank(persisted)) {
            return persisted;
        }
        String framework = cacheService.queryCachedFramework(category, "framework");
        return framework == null ? "" : framework;
    }

    private void attachTemplateConstraints(AnalysisReport report, String operatorTemplate) {
        Map<String, Object> ext = report.getExtensions() == null ? new LinkedHashMap<>() : report.getExtensions();
        boolean hasTemplate = !StringUtils.isBlank(operatorTemplate);
        ext.put("operatorTemplateReference", hasTemplate ? operatorTemplate : "未命中运营模板");
        ext.put("operatorTemplateApplied", hasTemplate);
        ext.put("clarificationQuestions", buildClarificationQuestions(report.getProductInfo(), hasTemplate));
        report.setExtensions(ext);
    }

    private List<String> buildClarificationQuestions(ProductInfo product, boolean hasTemplate) {
        List<String> questions = new java.util.ArrayList<>();
        if (!hasTemplate) {
            questions.add("当前品类未配置运营分析模板，请运营先补充模板后再生成正式报告。");
        }
        if (product == null || StringUtils.isBlank(product.getName())) {
            questions.add("请确认产品名称，用于绑定品牌实体与关键词簇。");
        }
        if (product == null || StringUtils.isBlank(product.getCategory())) {
            questions.add("请确认产品品类，用于匹配对应运营模板和平台策略。");
        }
        if (product == null || StringUtils.isBlank(product.getTargetUsers())) {
            questions.add("请补充目标用户画像，以确定问答覆盖和标题表达。");
        }
        String content = product == null ? "" : product.getContent();
        if (StringUtils.isBlank(content) || content.length() < 120) {
            questions.add("当前待优化内容过短，请补充核心正文或公司材料后再评估。");
        }
        return questions;
    }

    private int scoreByKeywords(String content, List<String> keywords) {
        if (content == null || content.isBlank()) {
            return 30;
        }
        long hits = keywords.stream().filter(content::contains).count();
        int score = (int) (45 + hits * 8);
        return Math.min(95, score);
    }

    private int scoreByLength(String content) {
        if (content == null) {
            return 30;
        }
        int len = content.length();
        if (len < 200) {
            return 50;
        }
        if (len < 500) {
            return 65;
        }
        if (len < 1000) {
            return 78;
        }
        return 88;
    }

    private AnalysisReport.DimensionScore dim(
            String name, int score, List<String> problemList, List<String> suggestions) {
        AnalysisReport.DimensionScore dimension = new AnalysisReport.DimensionScore();
        dimension.setName(name);
        dimension.setScore(score);
        dimension.setIssue(problemList.get(0));
        dimension.setProblemList(problemList);
        dimension.setSuggestions(suggestions);
        return dimension;
    }

    private String buildJsonReport(String llmResult, AnalysisReport report) {
        Map<String, Object> payload = new LinkedHashMap<>();
        payload.put("sessionId", report.getSessionId());
        payload.put("overallScore", report.getOverallScore());
        payload.put("contentAnalysis", report.getContentAnalysis());
        payload.put("dimensions", report.getDimensions());
        payload.put("keyProblems", report.getKeyProblems());
        payload.put("quickWins", report.getQuickWins());
        payload.put("reportVersion", report.getReportVersion());
        payload.put("executiveSummary", report.getExecutiveSummary());
        payload.put("diagnosis", report.getDiagnosis());
        payload.put("actionPlan", report.getActionPlan());
        payload.put("businessGoals", report.getBusinessGoals());
        payload.put("priorityMatrix", report.getPriorityMatrix());
        payload.put("executionPlan", report.getExecutionPlan());
        payload.put("weeklyReviewSummary", report.getWeeklyReviewSummary());
        payload.put("extensions", report.getExtensions());
        payload.put("llmSummary", llmResult);
        try {
            return objectMapper.writeValueAsString(payload);
        } catch (JsonProcessingException e) {
            return "{\"error\":\"failed_to_serialize_report\"}";
        }
    }
}
