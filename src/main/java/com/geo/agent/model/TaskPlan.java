package com.geo.agent.model;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

/**
 * 任务计划模型。
 *
 * 职责：
 * - 保存当前会话要执行的任务列表和游标状态。
 * 输入：
 * - 任务规划服务输出结果。
 * 输出：
 * - 编排层按 currentIndex 推进任务。
 * 边界：
 * - 不负责真实执行，仅负责计划状态记录。
 */
@Data
public class TaskPlan {
    private List<PlannedTask> tasks = new ArrayList<>();
    private int currentIndex;
    private boolean awaitingConfirmation;
    private String summary;
    private StepReflection latestReflection;

    public boolean completed() {
        return tasks == null || currentIndex >= tasks.size();
    }

    public PlannedTask currentTask() {
        if (tasks == null || currentIndex < 0 || currentIndex >= tasks.size()) {
            return null;
        }
        return tasks.get(currentIndex);
    }

    /**
     * 职责：在当前游标位置插入任务（用于回退补步，不推进游标）。
     * 输入：PlannedTask。
     * 输出：tasks 在 currentIndex 处插入一项。
     * 边界：task 为 null 时不操作。
     */
    public void insertTaskAtCurrent(PlannedTask task) {
        if (task == null) {
            return;
        }
        if (tasks == null) {
            tasks = new ArrayList<>();
        }
        int idx = Math.min(Math.max(0, currentIndex), tasks.size());
        tasks.add(idx, task);
    }
}
