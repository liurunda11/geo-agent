package com.geo.agent.service;

import com.geo.agent.model.AnalysisReport;
import com.geo.agent.model.ProductInfo;
import com.geo.agent.model.SkillExecutionContext;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * Skill 编排服务。
 *
 * 职责：
 * - 在执行分析或优化前选择可用技能并组装角色/模板提示。
 * 输入：
 * - 产品信息、分析报告、平台列表等业务上下文。
 * 输出：
 * - SkillExecutionContext（技能、角色提示、RAG 提示）。
 * 边界：
 * - 仅做轻量路由与提示拼装，不直接调用大模型。
 */
@Service
public class SkillOrchestrationService {

    private final CacheService cacheService;

    public SkillOrchestrationService(CacheService cacheService) {
        this.cacheService = cacheService;
    }

    public SkillExecutionContext forAnalyze(ProductInfo productInfo) {
        SkillExecutionContext context = new SkillExecutionContext();
        List<String> skills = new ArrayList<>();
        skills.add("GeoProcessSkill");
        skills.add("IntentHandlerSkill");
        skills.add("CaseTemplateSkill");
        skills.add("ResponseBuilderSkill");
        context.setSelectedSkills(skills);

        context.setRolePrompt("你是专业的 GEO 分析师，先诊断问题并给出可验证依据，再输出结构化报告。");
        String category = productInfo == null ? "" : nvl(productInfo.getCategory());
        String framework = cacheService.queryCachedFramework(category, "framework");
        String ragHint = framework == null || framework.isBlank()
                ? "未命中模板，请按5维分析框架执行：问答匹配度/结构化程度/引用权威性/实体完整性/语义覆盖面。"
                : "已命中分析模板，可作为 RAG 参考：" + framework;
        context.setRagHint(ragHint);
        context.setGuidancePrompt("执行前请确认可用 Skill："
                + String.join(", ", skills)
                + "。"
                + context.getRolePrompt()
                + " "
                + ragHint);
        return context;
    }

    public SkillExecutionContext forOptimize(AnalysisReport report, List<String> platforms) {
        SkillExecutionContext context = new SkillExecutionContext();
        List<String> skills = new ArrayList<>();
        skills.add("GeoProcessSkill");
        skills.add("CaseTemplateSkill");
        skills.add("ResponseBuilderSkill");
        context.setSelectedSkills(skills);

        context.setRolePrompt("你是专业的 GEO 优化师，必须基于分析报告问题项生成可执行优化建议。");
        String category = report != null && report.getProductInfo() != null
                ? nvl(report.getProductInfo().getCategory()) : "";
        List<String> hints = new ArrayList<>();
        if (platforms != null) {
            for (String platform : platforms) {
                String suggestion = cacheService.queryCachedSuggestion(category, nvl(platform).toLowerCase());
                if (suggestion != null && !suggestion.isBlank()) {
                    hints.add(platform + "模板：" + suggestion);
                }
            }
        }
        String ragHint = hints.isEmpty()
                ? "未命中平台模板，请按分平台动作清单输出并确保建议映射报告问题。"
                : "已命中优化模板，可作为 RAG 参考：" + String.join(" | ", hints);
        context.setRagHint(ragHint);
        context.setGuidancePrompt("执行前请确认可用 Skill："
                + String.join(", ", skills)
                + "。"
                + context.getRolePrompt()
                + " "
                + ragHint);
        return context;
    }

    private String nvl(String value) {
        return value == null ? "" : value;
    }
}
