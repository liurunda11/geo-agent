package com.geo.agent.prompt;

import com.geo.agent.model.AnalysisReport;
import com.geo.agent.model.ProductInfo;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
/**
 * 提示词模板服务。
 *
 * 职责：
 * - 生成分析、竞品、优化和平台说明的标准提示词模板。
 * 输入：
 * - 产品信息、报告摘要、平台列表等上下文数据。
 * 输出：
 * - 可直接发送给模型的提示词文本。
 * 边界：
 * - 仅负责模板拼装，不负责模型调用。
 */
public class PromptTemplates {
    private static final List<String> ANALYSIS_EXTENSION_SLOTS = List.of(
            "audiencePersonaVariants",
            "riskAndComplianceChecks",
            "channelSpecificToneGuide",
            "abTestHypotheses");

    /**
     * 职责：构建内容分析提示词。
     * 输入：product、content。
     * 输出：分析提示词文本。
     * 边界：空值通过 nv 处理，不做业务校验。
     */
    public String analysisPrompt(ProductInfo product, String content, String operatorTemplate) {
        List<String> extensionSectionLines = new ArrayList<>();
        for (String slot : ANALYSIS_EXTENSION_SLOTS) {
            extensionSectionLines.add("- " + slot + "：如有对应 skill/规则，请输出该 section；没有则输出空数组 []。");
        }
        return """
                你是一个GEO（生成式引擎优化）专家。
                请对给定内容做5维度分析，并输出“固定骨架 + 可扩展 section”结构化结果。

                产品信息：
                - 产品名：%s
                - 品类：%s
                - 定位：%s
                - 用户画像：%s

                内容素材：
                %s

                运营模板（高优先级参考，必须优先遵循）：
                %s

                评分维度（0-100）：
                1. 问答匹配度
                2. 结构化程度
                3. 引用权威性
                4. 实体完整性
                5. 语义覆盖面

                固定输出骨架（必须始终存在）：
                - reportVersion: "v2"
                - executiveSummary: 1段，面向业务方，解释当前阶段和优先方向
                - overallScore: 总分
                - dimensions: 5个维度，每个包含 name/score/issue/problemList/suggestions
                - keyProblems: 3条关键问题
                - quickWins: 3条快速优化动作
                - diagnosis: 至少5条，每条包含 title/impact/evidence/priority(P0|P1|P2)
                - actionPlan: 至少3个阶段（1-2周、3-6周、6周+），每阶段包含 objective/actions/expectedOutcome
                - businessGoals: 至少3条，包含 goal/metric/target/horizon
                - priorityMatrix: 至少3条，包含 initiative/impact/effort/priority
                - executionPlan: 至少3条，包含 task/owner/dueWindow/doneDefinition

                可扩展 section（写入 extensions 对象）：
                %s

                重要规则：
                - 输出 JSON，字段名严格使用英文键名；字段值用简洁中文。
                - 固定骨架字段不可省略，不可改名。
                - 允许在 extensions 下新增自定义 section，但不得污染固定骨架。
                - 遇到信息不足、模板未定义或存在歧义时，不得猜测；请在 extensions.clarificationQuestions 中给出待确认问题。
                """.formatted(
                nv(product.getName()),
                nv(product.getCategory()),
                nv(product.getPositioning()),
                nv(product.getTargetUsers()),
                nv(content),
                nv(operatorTemplate),
                String.join("\n", extensionSectionLines)
        );
    }

    /**
     * 职责：构建竞品分析提示词。
     * 输入：product、content。
     * 输出：竞品分析提示词文本。
     * 边界：不包含具体竞品数据抓取逻辑。
     */
    public String competitorPrompt(ProductInfo product, String content) {
        return """
                你是GEO竞品分析顾问。请分析该产品内容在生成式搜索场景中的竞品差距。

                产品信息：
                - 产品名：%s
                - 品类：%s
                - 定位：%s
                - 用户画像：%s

                当前内容：
                %s

                输出：
                1) 3个主要竞品方向（可按品牌/内容类型/信息结构）
                2) 与竞品相比最明显的3个短板
                3) 3个可形成差异化的机会点
                """.formatted(
                nv(product.getName()),
                nv(product.getCategory()),
                nv(product.getPositioning()),
                nv(product.getTargetUsers()),
                nv(content)
        );
    }

    /**
     * 职责：构建优化建议提示词。
     * 输入：report、platforms。
     * 输出：优化提示词文本。
     * 边界：依赖报告摘要字段，字段缺失时不补推理。
     */
    public String optimizePrompt(AnalysisReport report, List<String> platforms) {
        return """
                你是GEO优化顾问，请基于分析报告生成差异化优化建议。

                分析报告摘要：
                - 总分：%d
                - 关键问题：%s
                - 快速优化点：%s

                目标平台：%s

                平台适配要求：
                - Perplexity：重事实依据、引用来源、答案可验证性
                - ChatGPT Search：重问题覆盖、结构化答案、可追问扩展
                - Claude Search：重长上下文一致性、可解释性、语义完整度
                - 百度：重中文关键词相关性、时效性、权威来源
                - 小红书：重场景化种草表达、体验细节、口语化问答
                - 微信：重私域信任、实用指南、可转发结构

                输出：
                1) 总体优化策略（3-5条）
                2) 每个平台给出3条具体动作
                3) 给出3条差异化表达策略（强调与竞品不同）
                """.formatted(
                report.getOverallScore(),
                String.join("；", report.getKeyProblems()),
                String.join("；", report.getQuickWins()),
                String.join(", ", platforms)
        );
    }

    /**
     * 职责：返回平台特性摘要提示词。
     * 输入：无。
     * 输出：平台说明文本。
     * 边界：为静态模板，不随会话变化。
     */
    public String platformSpecsPrompt() {
        return """
                GEO平台特点摘要：
                Perplexity：可验证引用优先。
                ChatGPT：问答覆盖和结构化摘要优先。
                Claude：长上下文连贯与解释性优先。
                百度：中文语义召回和权威站点优先。
                小红书：生活方式场景与真实体验优先。
                微信：私域信任与可传播内容优先。
                """;
    }

    /**
     * 职责：空值归一化。
     * 输入：字符串 value。
     * 输出：非 null 字符串。
     * 边界：仅处理 null，不处理空白字符裁剪。
     */
    private String nv(String value) {
        return value == null ? "" : value;
    }
}
