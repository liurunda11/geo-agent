package com.geo.agent.service;

import com.geo.agent.model.ConversationSession;
import com.geo.agent.model.IntentResult;
import com.geo.agent.model.IntentType;
import com.geo.agent.model.PlannedTask;
import com.geo.agent.model.TaskPlan;
import com.geo.agent.model.TaskType;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * 任务规划服务。
 *
 * 职责：
 * - 基于意图结果生成可执行的分步任务计划。
 * 输入：
 * - IntentResult、ConversationSession。
 * 输出：
 * - TaskPlan。
 * 边界：
 * - 仅产出计划，不执行任务。
 */
@Service
public class TaskPlanningService {

    public TaskPlan build(IntentResult intent, ConversationSession session) {
        TaskPlan plan = new TaskPlan();
        List<PlannedTask> tasks = new ArrayList<>();

        if (intent.getIntentType() == IntentType.COLLECT_INFO) {
            tasks.add(task(TaskType.ASK_INFO, "补齐产品基础信息与内容素材", "IntentHandlerSkill"));
            plan.setSummary("计划：先补信息，再进入分析。");
        } else if (intent.getIntentType() == IntentType.COMPLETE) {
            tasks.add(task(TaskType.COMPLETE, "结束当前流程并准备导出", "ResponseBuilderSkill"));
            plan.setSummary("计划：确认完成并给出导出提示。");
        } else {
            if (intent.isNeedAnalyze()) {
                tasks.add(task(
                        TaskType.ANALYZE,
                        "由分析师生成结构化分析报告",
                        "GeoProcessSkill",
                        "CaseTemplateSkill",
                        "ResponseBuilderSkill"));
            }
            if (intent.isNeedOptimize()) {
                tasks.add(task(
                        TaskType.OPTIMIZE,
                        "由优化师基于分析报告生成优化建议",
                        "GeoProcessSkill",
                        "CaseTemplateSkill",
                        "ResponseBuilderSkill"));
            }
            if (tasks.isEmpty()) {
                tasks.add(task(TaskType.ASK_INFO, "确认目标并补充必要信息", "IntentHandlerSkill"));
            }
            plan.setSummary("计划：" + buildSummary(tasks, session));
        }

        plan.setTasks(tasks);
        plan.setCurrentIndex(0);
        plan.setAwaitingConfirmation(true);
        return plan;
    }

    private String buildSummary(List<PlannedTask> tasks, ConversationSession session) {
        List<String> pieces = new ArrayList<>();
        for (PlannedTask task : tasks) {
            pieces.add(task.getDescription() + "(skills=" + String.join("/", task.getSkillHints()) + ")");
        }
        if (session.getReport() != null) {
            pieces.add("当前会话已存在分析报告，可直接进入后续任务");
        }
        return String.join(" -> ", pieces);
    }

    private PlannedTask task(TaskType type, String description, String... skillHints) {
        PlannedTask task = new PlannedTask();
        task.setType(type);
        task.setDescription(description);
        task.setRequiresConfirmation(true);
        task.setSkillHints(new ArrayList<>(Arrays.asList(skillHints)));
        return task;
    }

    /**
     * 职责：供编排层在分析失败（信息不足）时插入的补信息任务。
     * 输入：无。
     * 输出：与主计划一致的 ASK_INFO 节点。
     * 边界：仅创建对象，不修改会话。
     */
    public PlannedTask newAskInfoFallbackTask() {
        return task(
                TaskType.ASK_INFO,
                "补齐产品基础信息与内容素材（计划自动插入）",
                "IntentHandlerSkill");
    }

    /**
     * 职责：供编排层在优化前缺少报告时插入的分析任务。
     * 输入：无。
     * 输出：与主计划一致的 ANALYZE 节点。
     * 边界：仅创建对象，不修改会话。
     */
    public PlannedTask newAnalyzeFallbackTask() {
        return task(
                TaskType.ANALYZE,
                "由分析师生成结构化分析报告（计划自动插入）",
                "GeoProcessSkill",
                "CaseTemplateSkill",
                "ResponseBuilderSkill");
    }
}
