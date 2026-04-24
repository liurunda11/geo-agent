package com.geo.agent.model;

import java.util.ArrayList;
import java.util.List;
import lombok.Data;

/**
 * 优化建议模型。
 *
 * 职责：
 * - 承载优化阶段生成的通用建议与分平台建议。
 * 输入：
 * - 优化服务输出的标题、结构、引用、关键词等建议项。
 * 输出：
 * - 前端展示、导出报告和缓存沉淀可复用的数据对象。
 * 边界：
 * - 仅做数据承载，不包含平台策略计算逻辑。
 */
@Data
public class Recommendation {
    private List<String> titleRecommendations = new ArrayList<>();
    private List<String> qaRecommendations = new ArrayList<>();
    private List<String> structureRecommendations = new ArrayList<>();
    private List<String> citationRecommendations = new ArrayList<>();
    private List<String> keywordRecommendations = new ArrayList<>();
    private String summary;
    private List<PlatformAdvice> platformAdvices = new ArrayList<>();
    private List<String> differentiationIdeas = new ArrayList<>();
    private String rawResult;

    /**
     * 平台建议子模型。
     *
     * 职责：
     * - 表达单个平台对应的动作建议清单。
     * 输入：
     * - 平台名称与动作列表。
     * 输出：
     * - 供前端按平台分栏展示的结构。
     * 边界：
     * - 不定义动作生成规则。
     */
    @Data
    public static class PlatformAdvice {
        private String platform;
        private List<String> actions = new ArrayList<>();
    }
}
