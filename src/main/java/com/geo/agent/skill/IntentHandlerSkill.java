package com.geo.agent.skill;

import dev.langchain4j.agent.tool.Tool;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
/**
 * 用户意图识别技能。
 *
 * 职责：
 * - 识别用户意图并给出处理策略标签。
 * 输入：
 * - 用户消息与当前阶段。
 * 输出：
 * - 意图枚举字符串与对应策略描述。
 * 边界：
 * - 使用规则匹配，不进行模型分类推理。
 */
public class IntentHandlerSkill {

    /**
     * 职责：识别用户意图。
     * 输入：userMessage、currentPhase。
     * 输出：intent 枚举字符串。
     * 边界：规则命中有限，可能需要上层兜底。
     */
    @Tool("用户意图识别 - 根据用户消息和当前阶段判断意图")
    public String recognizeIntent(String userMessage, String currentPhase) {
        if (containsAny(userMessage, List.of("完成", "结束", "确认", "好了"))) {
            return "COMPLETE";
        }
        if (containsAny(userMessage, List.of("详细", "深入", "具体", "展开"))) {
            return "ITERATE_DEEP";
        }
        if (containsAny(userMessage, List.of("perplexity", "chatgpt", "claude", "百度", "小红书", "微信"))) {
            return "PLATFORM_FOCUS";
        }
        if (containsAny(userMessage, List.of("分析", "开始", "优化", "建议"))) {
            return "TRIGGER_ACTION";
        }
        return "CONTINUE_COLLECT";
    }

    /**
     * 职责：生成意图对应的处理策略描述。
     * 输入：intent、context。
     * 输出：策略文本。
     * 边界：仅返回描述，不触发实际动作。
     */
    @Tool("处理用户意图 - 返回处理策略")
    public String handleIntent(String intent, String context) {
        return switch (intent) {
            case "COMPLETE" -> "确认完成，导出报告";
            case "ITERATE_DEEP" -> "深入分析用户指定的维度，给出更详细的建议";
            case "PLATFORM_FOCUS" -> "聚焦用户指定的平台，生成针对性建议";
            case "TRIGGER_ACTION" -> "根据当前阶段触发相应动作";
            case "CONTINUE_COLLECT" -> "继续收集信息，解析用户输入";
            default -> "要求用户明确下一步操作";
        };
    }

    private boolean containsAny(String input, List<String> markers) {
        if (input == null) {
            return false;
        }
        String lower = input.toLowerCase();
        return markers.stream().anyMatch(m -> lower.contains(m.toLowerCase()));
    }
}
