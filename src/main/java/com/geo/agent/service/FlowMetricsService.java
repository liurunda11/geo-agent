package com.geo.agent.service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Service;

/**
 * 流程可观测性计数（进程内内存，零外部依赖）。
 *
 * 职责：
 * - 为 1.0 小团队提供低成本指标：计划、确认、任务成功、导出、回退插入。
 * 输入：
 * - 编排层在关键节点调用 record*。
 * 输出：
 * - snapshot() 供日志或内部观测扩展使用。
 * 边界：
 * - 重启清零；不做持久化；比率由 snapshot 内派生字段给出近似值。
 */
@Service
public class FlowMetricsService {

    private final AtomicLong plansCreated = new AtomicLong();
    private final AtomicLong plansConfirmed = new AtomicLong();
    private final AtomicLong plansCancelled = new AtomicLong();
    private final AtomicLong planRoundsCompleted = new AtomicLong();
    private final AtomicLong taskAnalyzeSucceeded = new AtomicLong();
    private final AtomicLong taskOptimizeSucceeded = new AtomicLong();
    private final AtomicLong taskFlowCompleteSucceeded = new AtomicLong();
    private final AtomicLong exportsSucceeded = new AtomicLong();
    private final AtomicLong fallbackAskInfoInserted = new AtomicLong();
    private final AtomicLong fallbackAnalyzeInserted = new AtomicLong();

    public void recordPlanCreated() {
        plansCreated.incrementAndGet();
    }

    public void recordPlanConfirmed() {
        plansConfirmed.incrementAndGet();
    }

    public void recordPlanCancelled() {
        plansCancelled.incrementAndGet();
    }

    public void recordPlanRoundCompleted() {
        planRoundsCompleted.incrementAndGet();
    }

    public void recordTaskAnalyzeSucceeded() {
        taskAnalyzeSucceeded.incrementAndGet();
    }

    public void recordTaskOptimizeSucceeded() {
        taskOptimizeSucceeded.incrementAndGet();
    }

    public void recordTaskFlowCompleteSucceeded() {
        taskFlowCompleteSucceeded.incrementAndGet();
    }

    public void recordExportSucceeded() {
        exportsSucceeded.incrementAndGet();
    }

    public void recordFallbackAskInfoInserted() {
        fallbackAskInfoInserted.incrementAndGet();
    }

    public void recordFallbackAnalyzeInserted() {
        fallbackAnalyzeInserted.incrementAndGet();
    }

    /**
     * 职责：返回当前计数与简单派生比率（便于人工看板/日志）。
     * 输入：无。
     * 输出：有序 Map，含原始计数与 confirmRate、exportPerPlanRound 等近似字段。
     * 边界：分母为 0 时比率为 null。
     */
    public Map<String, Object> snapshot() {
        Map<String, Object> m = new LinkedHashMap<>();
        long pc = plansCreated.get();
        long pcf = plansConfirmed.get();
        long pr = planRoundsCompleted.get();
        long ex = exportsSucceeded.get();
        long adj = plansCancelled.get() + fallbackAskInfoInserted.get() + fallbackAnalyzeInserted.get();

        m.put("plansCreated", pc);
        m.put("plansConfirmed", pcf);
        m.put("plansCancelled", plansCancelled.get());
        m.put("planRoundsCompleted", pr);
        m.put("taskAnalyzeSucceeded", taskAnalyzeSucceeded.get());
        m.put("taskOptimizeSucceeded", taskOptimizeSucceeded.get());
        m.put("taskFlowCompleteSucceeded", taskFlowCompleteSucceeded.get());
        m.put("exportsSucceeded", ex);
        m.put("fallbackAskInfoInserted", fallbackAskInfoInserted.get());
        m.put("fallbackAnalyzeInserted", fallbackAnalyzeInserted.get());

        m.put("confirmRateApprox", pc == 0 ? null : round3((double) pcf / pc));
        m.put("roundPerConfirmApprox", pcf == 0 ? null : round3((double) pr / pcf));
        m.put("exportPerRoundApprox", pr == 0 ? null : round3((double) ex / pr));
        m.put("adjustmentRateApprox", pc == 0 ? null : round3((double) adj / pc));

        m.put(
                "_hints",
                "confirmRateApprox=plansConfirmed/plansCreated; "
                        + "exportPerRoundApprox=exportsSucceeded/planRoundsCompleted; "
                        + "adjustmentRateApprox=(cancel+fallbacks)/plansCreated");
        return m;
    }

    private static Double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }
}
