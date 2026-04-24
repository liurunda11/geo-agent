package com.geo.agent.skill;

import dev.langchain4j.agent.tool.Tool;
import org.springframework.stereotype.Component;

@Component
/**
 * 阶段响应构建技能。
 *
 * 职责：
 * - 按阶段和意图生成响应文案。
 * 输入：
 * - phase、context、userIntent。
 * 输出：
 * - 面向用户的回复文本。
 * 边界：
 * - 仅做文案拼装，不调用业务服务。
 */
public class ResponseBuilderSkill {

    /**
     * 职责：根据阶段与意图构造回复。
     * 输入：phase、context、userIntent。
     * 输出：回复文本。
     * 边界：未知阶段返回默认提示。
     */
    @Tool("生成阶段响应 - 根据当前阶段和上下文生成回复")
    public String buildResponse(String phase, String context, String userIntent) {
        return switch (phase) {
            case "COLLECTING_INFO" -> buildCollectingResponse(context);
            case "ANALYZING" -> "正在分析中，请稍候...";
            case "SHOWING_RESULTS" -> buildResultResponse(context);
            case "ITERATING" -> buildIteratingResponse(context, userIntent);
            case "COMPLETED" -> "流程已完成";
            default -> "请按流程操作";
        };
    }

    private String buildCollectingResponse(String context) {
        return "请提供产品信息：" + context;
    }

    private String buildResultResponse(String context) {
        return "分析完成！\n" + context + "\n回复'优化'或'开始优化'生成建议。";
    }

    private String buildIteratingResponse(String context, String userIntent) {
        if ("ITERATE_DEEP".equals(userIntent)) {
            return "深度分析：" + context;
        }
        return "优化建议已更新：" + context;
    }
}
