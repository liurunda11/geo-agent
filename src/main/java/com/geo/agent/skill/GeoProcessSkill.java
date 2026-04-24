package com.geo.agent.skill;

import dev.langchain4j.agent.tool.Tool;
import org.springframework.stereotype.Component;

@Component
/**
 * GEO 流程知识技能。
 *
 * 职责：
 * - 提供 GEO 标准流程说明与阶段模板。
 * 输入：
 * - 当前阶段字符串。
 * 输出：
 * - 流程文案或阶段响应模板。
 * 边界：
 * - 不执行具体业务动作，仅输出流程知识。
 */
public class GeoProcessSkill {

    /**
     * 职责：返回完整 GEO 流程说明。
     * 输入：无。
     * 输出：流程文本。
     * 边界：不包含会话上下文个性化信息。
     */
    @Tool("GEO分析最佳流程 - 返回已验证的用户满意报告的标准交互流程")
    public String getOptimalProcess() {
        return """
                # GEO分析最佳流程（已验证）

                ## 阶段1：信息收集（必须完整）
                - 产品名、品类、定位
                - 目标用户画像
                - 待分析内容素材
                - 确保4个信息都收集完再进入下一阶段

                ## 阶段2：触发分析
                - 用户确认"开始分析"或点击分析按钮
                - 调用analyze工具
                - 返回5维度评分 + 关键问题

                ## 阶段3：结果展示
                - 先总结总分
                - 列出关键问题（最多3条）
                - 给出快速优化建议（最多3条）
                - 询问用户是否需要深入某个点

                ## 阶段4：优化建议
                - 根据用户反馈或指定平台生成建议
                - 生成具体可执行的建议
                - 提供具体示例

                ## 阶段5：迭代优化
                - 用户说"再详细"→深入分析该维度
                - 用户说"针对XX平台"→聚焦特定平台
                - 用户说"满意"→确认完成

                ## 关键原则
                - 每轮对话必须明确告知当前阶段
                - 不要一次性输出大量信息
                - 每次迭代都要确认用户满意度
                """;
    }

    /**
     * 职责：返回指定阶段模板。
     * 输入：phase。
     * 输出：模板文本。
     * 边界：未知阶段返回默认提示。
     */
    @Tool("获取当前阶段的标准响应模板")
    public String getPhaseResponseTemplate(String phase) {
        return switch (phase) {
            case "COLLECTING_INFO" -> """
                    阶段1/5（收集产品信息）：请提供以下信息
                    - 产品名称
                    - 产品品类
                    - 产品定位
                    - 目标用户
                    - 待分析内容（可选）
                    格式：产品名=XX；品类=XX...
                    """;
            case "ANALYZING" -> "正在分析中，请稍候...";
            case "SHOWING_RESULTS" -> """
                    阶段3/5（结果展示）：分析完成！
                    总分：{score}/100
                    关键问题：{issues}
                    快速优化：{quickWins}
                    回复"优化"进入下一阶段
                    """;
            case "ITERATING" -> """
                    阶段4/5（迭代优化）：已生成优化建议
                    你可以：
                    - 说"针对XX平台"聚焦特定平台
                    - 说"更详细"深入展开
                    - 说"完成"结束流程
                    """;
            case "COMPLETED" -> "阶段5/5：流程已完成，感谢使用！";
            default -> "请按流程依次完成各阶段";
        };
    }
}
