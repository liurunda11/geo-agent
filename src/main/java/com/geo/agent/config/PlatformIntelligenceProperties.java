package com.geo.agent.config;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 各平台推荐机制画像配置：用于分析报告解释“为何被推荐”。
 */
@Data
@ConfigurationProperties(prefix = "geo.platform-intelligence")
public class PlatformIntelligenceProperties {

    private Map<String, PlatformProfile> profiles = new LinkedHashMap<>();

    @Data
    public static class PlatformProfile {
        /** 推荐逻辑：模型偏好的排序/取舍依据 */
        private List<String> recommendationLogic = new ArrayList<>();
        /** 主要信息信源：模型更常参考的来源类型 */
        private List<String> majorSources = new ArrayList<>();
        /** 高命中标题特征 */
        private List<String> titlePatterns = new ArrayList<>();
        /** 高命中内容特征 */
        private List<String> contentPatterns = new ArrayList<>();
        /** 模板元数据：来源样本数、最近验证时间、分析师、置信度 */
        private TemplateMeta templateMeta = new TemplateMeta();
    }

    @Data
    public static class TemplateMeta {
        private int sampleSize = 0;
        private String lastValidatedAt = "";
        private String analyst = "";
        private double confidenceScore = 1.0;
    }
}
