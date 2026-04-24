package com.geo.agent.service;

import com.geo.agent.model.ConversationSession;
import com.geo.agent.model.PlannedTask;
import com.geo.agent.model.StepReflection;
import org.springframework.stereotype.Service;

/**
 * 步骤反思服务。
 *
 * 职责：
 * - 在每个任务完成后生成轻量反思记录，供后续迭代复盘。
 * 输入：
 * - session、task、assistantMessage。
 * 输出：
 * - 结构化文本反思。
 * 边界：
 * - 仅生成短反思，不做长期评测分析。
 */
@Service
public class StepReflectionService {

    public StepReflection reflect(ConversationSession session, PlannedTask task, String assistantMessage) {
        int historySize = session.getHistory() == null ? 0 : session.getHistory().size();
        StepReflection reflection = new StepReflection();
        reflection.setTaskType(task == null ? "unknown" : task.getType().name());
        reflection.setPhase(session.getPhase() == null ? "unknown" : session.getPhase().name());
        reflection.setHistorySize(historySize);
        reflection.setOutcomePreview(brief(assistantMessage));
        reflection.setTimestamp(System.currentTimeMillis());
        return reflection;
    }

    private String brief(String message) {
        if (message == null || message.isBlank()) {
            return "empty";
        }
        return message.length() <= 40 ? message : message.substring(0, 40) + "...";
    }
}
