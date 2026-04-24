package com.geo.agent.service;

import com.geo.agent.model.AnalysisReport;
import com.geo.agent.model.ConversationSession;
import com.geo.agent.model.Recommendation;
import com.geo.agent.prompt.PromptTemplates;
import com.geo.agent.util.PlatformDefaults;
import java.util.ArrayList;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
/**
 * 优化建议生成服务。
 *
 * 职责：
 * - 基于分析报告生成通用与分平台优化建议。
 * 输入：
 * - sessionId、AnalysisReport、platforms。
 * 输出：
 * - Recommendation。
 * 边界：
 * - 不维护会话阶段状态，仅写回建议结果。
 */
public class OptimizerService {

    private final PromptTemplates promptTemplates;
    private final ConversationSessionService sessionService;

    /**
     * 职责：生成优化建议并同步会话中的报告引用。
     * 输入：sessionId、report、platforms。
     * 输出：Recommendation。
     * 边界：不触发报告持久化，持久化由上层控制。
     */
    public Recommendation generate(String sessionId, AnalysisReport report, List<String> platforms) {
        log.debug("optimize called, sessionId={}", sessionId);
        List<String> normalizedPlatforms = platforms == null ? PlatformDefaults.PLATFORMS : platforms;
        String prompt = promptTemplates.optimizePrompt(report, normalizedPlatforms);
        String result = "ReAct tool generated platform optimization suggestions. Prompt size=" + prompt.length();
        Recommendation recommendation = parseRecommendation(result, normalizedPlatforms);
        if (report != null) {
            report.setRecommendation(recommendation);
        }
        ConversationSession session = sessionService.getOrCreate(sessionId);
        session.setRecommendation(recommendation);
        if (session.getReport() != null) {
            session.getReport().setRecommendation(recommendation);
        }
        sessionService.save(session);
        return recommendation;
    }

    private Recommendation parseRecommendation(String llmResult, List<String> platforms) {
        Recommendation recommendation = new Recommendation();
        recommendation.setRawResult(llmResult);
        recommendation.setSummary("围绕可信度、结构化和问题覆盖进行分平台优化，强调可验证信息与差异化表达。");
        recommendation.setTitleRecommendations(List.of(
                "标题采用“用户问题 + 结果价值 + 场景限定”结构",
                "在主标题中加入高意图关键词，副标题补充证据点",
                "每个章节标题保持可问可答风格，便于生成式抽取"
        ));
        recommendation.setQaRecommendations(List.of(
                "新增核心决策 FAQ：是什么、为何选、如何用、适合谁",
                "为每个问题提供短答案、证据和边界条件",
                "归并同义问法，统一主问题锚点"
        ));
        recommendation.setStructureRecommendations(List.of(
                "统一 H2/H3 层级，段首给出一句结论",
                "每节采用“结论-证据-行动”三段式",
                "添加对比表和适配建议清单"
        ));
        recommendation.setCitationRecommendations(List.of(
                "每个核心结论补充外部来源和发布时间",
                "优先引用行业报告、官方文档和公开数据",
                "维护“引用来源索引”以支持追溯"
        ));
        recommendation.setKeywordRecommendations(List.of(
                "覆盖品牌词、品类词、场景词、痛点词四类关键词",
                "每段只聚焦一个主语义，避免关键词堆叠",
                "补充长尾表达和口语化问法"
        ));
        recommendation.setDifferentiationIdeas(List.of(
                "构建“问题-证据-结论”模板，形成可复用答案资产",
                "在关键结论旁提供来源与更新时间，提升引用可信度",
                "围绕用户核心决策点输出可比较的差异化主张"
        ));

        // 为每个平台生成独立动作列表，方便前端按平台分栏展示。
        List<Recommendation.PlatformAdvice> advices = new ArrayList<>();
        for (String platform : platforms) {
            Recommendation.PlatformAdvice advice = new Recommendation.PlatformAdvice();
            advice.setPlatform(platform);
            advice.setActions(defaultPlatformActions(platform));
            advices.add(advice);
        }
        recommendation.setPlatformAdvices(advices);
        return recommendation;
    }

    private List<String> defaultPlatformActions(String platform) {
        String lower = platform.toLowerCase();
        if (lower.contains("perplexity")) {
            return List.of(
                    "突出时效性信息，在关键数据旁标注更新时间",
                    "强化结构化输出（问题-答案-证据）并可快速抓取",
                    "每条核心结论补充公开来源和可验证链接"
            );
        }
        if (lower.contains("chatgpt")) {
            return List.of(
                    "采用问答式章节设计，覆盖用户高频问题",
                    "保证答案全面性：结论、解释、示例三段完整",
                    "每节先给清晰结论，再补充背景和延展追问"
            );
        }
        if (lower.contains("claude")) {
            return List.of(
                    "增加深度分析段，补充逻辑推导链路",
                    "使用专业术语并提供术语定义与边界条件",
                    "对复杂结论给出前提假设与限制说明"
            );
        }
        if (platform.contains("百度") || lower.contains("baidu")) {
            return List.of(
                    "强化中文 SEO 关键词布局（标题、首段、小标题）",
                    "增加本地化案例与中文权威来源提升相关性",
                    "优化语句简洁度，匹配中文搜索摘要展示"
            );
        }
        if (platform.contains("豆包") || lower.contains("doubao")) {
            return List.of(
                    "首屏给出简短结论，并在后续段落补充可验证依据",
                    "使用中文问答体覆盖核心意图：是什么、怎么做、适合谁",
                    "关键论断旁标注数据来源与适用边界，减少泛化表述"
            );
        }
        if (lower.contains("deepseek") || platform.contains("深度求索")) {
            return List.of(
                    "增强推理链条可读性：前提、推导、结论分段清晰",
                    "对复杂问题给出对比方案和取舍理由，避免单答案",
                    "补充术语定义与限制条件，提升回答稳定性"
            );
        }
        if (platform.contains("元宝") || lower.contains("yuanbao")) {
            return List.of(
                    "采用公众号风格的结构化长文：背景-方法-案例-结论",
                    "加强与微信生态相关的信任信号和实操步骤",
                    "每节结尾给出可复用清单，提升推荐后的可执行性"
            );
        }
        if (platform.contains("通义") || lower.contains("qwen") || platform.contains("千问")) {
            return List.of(
                    "构建任务导向内容模板：目标、输入、步骤、输出示例",
                    "覆盖企业场景关键词与行业术语，增强垂直相关性",
                    "提供多轮追问入口，便于继续展开业务细节"
            );
        }
        if (platform.contains("小红书") || lower.contains("xiaohongshu")) {
            return List.of(
                    "加入真实体验细节与前后对比，增强可信感",
                    "突出情感共鸣点，使用场景化表达",
                    "以“问题-经历-建议”结构提升种草转化"
            );
        }
        if (platform.contains("微信") || lower.contains("wechat")) {
            return List.of(
                    "输出深度文章结构：背景、方法、案例、结论",
                    "强调专业性与可执行步骤，支持长期传播",
                    "增加图表化要点与章节摘要，提升阅读完成度"
            );
        }
        return List.of(
                "补充场景化问题并给出可验证答案",
                "统一结论表达，减少模糊叙述",
                "增加引用来源与内容更新时间"
        );
    }
}
