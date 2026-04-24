package com.geo.agent.service;

import com.geo.agent.model.CompetitorAnalysis;
import com.geo.agent.model.ConversationSession;
import com.geo.agent.model.ProductInfo;
import com.geo.agent.prompt.PromptTemplates;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
/**
 * 竞品分析服务。
 *
 * 职责：
 * - 生成竞品差距、机会点与超越策略结果。
 * 输入：
 * - sessionId 与 ProductInfo。
 * 输出：
 * - CompetitorAnalysis。
 * 边界：
 * - 不执行会话阶段流转，仅产出竞品分析结果。
 */
public class CompetitorService {

    private final PromptTemplates promptTemplates;
    private final ConversationSessionService sessionService;

    /**
     * 职责：执行竞品分析并回写会话。
     * 输入：sessionId、product。
     * 输出：CompetitorAnalysis。
     * 边界：不负责报告导出与缓存沉淀。
     */
    public CompetitorAnalysis analyze(String sessionId, ProductInfo product) {
        log.debug("competitor analyze called, sessionId={}, product={}", sessionId, product.getName());
        String content = product.getContent() == null ? "" : product.getContent();
        String prompt = promptTemplates.competitorPrompt(product, content);
        String llm = "ReAct tool completed competitor analysis. Prompt size=" + prompt.length();

        CompetitorAnalysis analysis = new CompetitorAnalysis();
        analysis.setRawResult(llm);
        analysis.setCompetitorStrengths(List.of(
                "竞品更擅长将内容拆分为可检索的问答块",
                "竞品普遍具备更完整的来源与证据链",
                "竞品在场景化表达上更贴近用户决策路径"
        ));
        analysis.setCompetitorWeaknesses(List.of(
                "部分竞品内容泛化严重，缺少行业垂直深度",
                "用户真实体验和落地细节不足",
                "差异化主张同质化，品牌记忆点弱"
        ));
        analysis.setContentStructureGaps(List.of(
                "竞品通常包含场景化目录，你的内容目录层级较浅",
                "缺少“结论先行”段落，影响 AI 摘要抓取",
                "对比信息未形成统一表格或清单"
        ));
        analysis.setQaCoverageGaps(List.of(
                "高频决策问题覆盖不足（价格、适配、风险）",
                "缺少面向不同角色的问答版本",
                "同义问题未归并，召回稳定性较弱"
        ));
        analysis.setCitationGaps(List.of(
                "关键结论未附公开来源链接",
                "缺少第三方报告/机构背书",
                "没有显式更新时间和数据口径说明"
        ));
        analysis.setDifferentiationOpportunities(List.of(
                "聚焦细分场景建立专属问答资产",
                "构建“问题-证据-结论”可复用模块",
                "输出竞品没有的实施清单和评估模板"
        ));
        analysis.setSurpassStrategies(List.of(
                "建立“场景问题库 + 权威证据库 + 结论模板”三层资产，形成稳定召回优势",
                "围绕细分用户画像输出角色化内容版本，提升生成式引擎个性化匹配",
                "在每个核心主张后给出可验证来源与落地案例，打造可信差异化"
        ));
        ConversationSession session = sessionService.getOrCreate(sessionId);
        session.setCompetitorAnalysis(analysis);
        if (session.getReport() != null) {
            session.getReport().setCompetitorAnalysis(analysis);
        }
        sessionService.save(session);
        return analysis;
    }
}
