package com.geo.agent.service;

import com.geo.agent.model.ConversationSession;
import com.geo.agent.model.IntentResult;
import com.geo.agent.model.IntentType;
import com.geo.agent.model.ProductInfo;
import com.geo.agent.util.StringUtils;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;

/**
 * 意图分析服务。
 *
 * 职责：
 * - 将用户消息转换为可规划的结构化意图结果。
 * 输入：
 * - userMessage、session。
 * 输出：
 * - IntentResult。
 * 边界：
 * - 使用轻量规则识别，不依赖外部模型调用。
 */
@Service
public class IntentAnalysisService {

    public IntentResult analyze(String userMessage, ConversationSession session) {
        IntentResult result = new IntentResult();
        ProductInfo info = session.getProductInfo() == null ? new ProductInfo() : session.getProductInfo();
        result.setMissingFields(detectMissingFields(info));

        String message = userMessage == null ? "" : userMessage.toLowerCase();
        if (containsAny(message, "完成", "结束", "导出")) {
            result.setIntentType(IntentType.COMPLETE);
            result.setNeedCompletion(true);
            result.setReason("用户明确表达结束或导出诉求。");
            return result;
        }
        if (containsAny(message, "优化", "改写", "建议")) {
            result.setIntentType(IntentType.OPTIMIZE);
            result.setNeedOptimize(true);
            result.setNeedAnalyze(session.getReport() == null);
            result.setReason("用户希望生成优化建议。");
            return result;
        }
        if (containsAny(message, "分析", "评估", "诊断")) {
            result.setIntentType(IntentType.ANALYZE);
            result.setNeedAnalyze(true);
            result.setReason("用户明确触发分析。");
            return result;
        }
        if (!result.getMissingFields().isEmpty()) {
            result.setIntentType(IntentType.COLLECT_INFO);
            result.setReason("产品信息仍不完整，需继续补齐。");
            return result;
        }
        result.setIntentType(IntentType.ANALYZE);
        result.setNeedAnalyze(true);
        result.setReason("信息完整，默认进入分析流程。");
        return result;
    }

    private List<String> detectMissingFields(ProductInfo info) {
        List<String> missing = new ArrayList<>();
        if (StringUtils.isBlank(info.getName())) {
            missing.add("name");
        }
        if (StringUtils.isBlank(info.getCategory())) {
            missing.add("category");
        }
        if (StringUtils.isBlank(info.getPositioning())) {
            missing.add("positioning");
        }
        if (StringUtils.isBlank(info.getTargetUsers())) {
            missing.add("targetUsers");
        }
        if (StringUtils.isBlank(info.getContent())) {
            missing.add("content");
        }
        return missing;
    }

    private boolean containsAny(String message, String... keywords) {
        for (String keyword : keywords) {
            if (message.contains(keyword.toLowerCase())) {
                return true;
            }
        }
        return false;
    }
}
