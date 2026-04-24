package com.geo.agent.skill;

import dev.langchain4j.agent.tool.Tool;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
/**
 * 案例模板技能。
 *
 * 职责：
 * - 提供按品类查询与保存案例模板能力。
 * 输入：
 * - category、framework、维度列表与建议列表。
 * 输出：
 * - 模板查询结果文本或更新后的模板库。
 * 边界：
 * - 当前仅维护内存模板，不做持久化。
 */
public class CaseTemplateSkill {

    private final Map<String, CaseTemplate> caseTemplates = new HashMap<>();

    public CaseTemplateSkill() {
        caseTemplates.put("教育硬件", new CaseTemplate(
                "教育硬件",
                "5维度分析模板",
                List.of("问答匹配度", "结构化程度", "引用权威性", "实体完整性", "语义覆盖面"),
                List.of("标题使用问答式", "添加对比表格", "补充第三方数据")
        ));
    }

    /**
     * 职责：查询相似品类模板。
     * 输入：category。
     * 输出：模板文本或默认提示。
     * 边界：未命中时不自动生成新模板。
     */
    @Tool("案例模板查询 - 根据品类查找相似案例模板")
    public String findSimilarCaseTemplate(String category) {
        CaseTemplate template = caseTemplates.get(category);
        if (template != null) {
            return """
                    【参考模板】
                    品类：%s
                    分析框架：%s
                    维度：%s
                    优化建议：%s
                    """.formatted(
                    template.category,
                    template.frameworkName,
                    String.join("、", template.dimensions),
                    String.join("、", template.recommendations)
            );
        }
        return "未找到相似模板，使用标准5维度分析框架";
    }

    /**
     * 职责：保存案例模板。
     * 输入：category、frameworkName、dimensions、recommendations。
     * 输出：无（更新内存模板）。
     * 边界：不校验模板质量与重复度。
     */
    @Tool("保存案例模板 - 将成功案例保存为模板")
    public void saveCaseTemplate(String category, String frameworkName,
                                 List<String> dimensions, List<String> recommendations) {
        caseTemplates.put(category, new CaseTemplate(category, frameworkName, dimensions, recommendations));
    }

    private static class CaseTemplate {
        String category;
        String frameworkName;
        List<String> dimensions;
        List<String> recommendations;

        CaseTemplate(String category, String frameworkName, List<String> dimensions, List<String> recommendations) {
            this.category = category;
            this.frameworkName = frameworkName;
            this.dimensions = dimensions;
            this.recommendations = recommendations;
        }
    }
}
