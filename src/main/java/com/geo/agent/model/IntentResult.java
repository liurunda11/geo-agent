package com.geo.agent.model;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

/**
 * 意图分析结果。
 *
 * 职责：
 * - 承载一次意图识别后的结构化输出。
 * 输入：
 * - 用户消息、会话状态和产品信息。
 * 输出：
 * - 供任务规划服务生成执行计划。
 * 边界：
 * - 仅保存识别结果，不负责任务编排。
 */
@Data
public class IntentResult {
    private IntentType intentType = IntentType.UNKNOWN;
    private boolean needAnalyze;
    private boolean needOptimize;
    private boolean needCompletion;
    private List<String> missingFields = new ArrayList<>();
    private String reason;
}
