package com.geo.agent.service;

import com.geo.agent.config.PlatformIntelligenceProperties;
import com.geo.agent.util.PlatformDefaults;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class PlatformIntelligenceService {

    private static final double REVALIDATION_THRESHOLD = 0.75;
    private final PlatformIntelligenceProperties properties;
    private final ConfigPersistenceQueryService configPersistenceQueryService;

    public List<Map<String, Object>> buildProfilesForReport(String content) {
        List<Map<String, Object>> dbProfiles =
                configPersistenceQueryService.findEnabledPlatformProfiles(PlatformDefaults.PLATFORMS);
        if (!dbProfiles.isEmpty()) {
            for (Map<String, Object> item : dbProfiles) {
                @SuppressWarnings("unchecked")
                List<String> titlePatterns = (List<String>) item.getOrDefault("titlePatterns", List.of());
                @SuppressWarnings("unchecked")
                List<String> contentPatterns = (List<String>) item.getOrDefault("contentPatterns", List.of());
                item.put("likelyHitSignals", inferLikelySignals(content, titlePatterns, contentPatterns));
            }
            return dbProfiles;
        }
        List<Map<String, Object>> output = new ArrayList<>();
        for (String platform : PlatformDefaults.PLATFORMS) {
            PlatformIntelligenceProperties.PlatformProfile profile = resolve(platform);
            if (profile == null) {
                continue;
            }
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("platform", platform);
            item.put("recommendationLogic", profile.getRecommendationLogic());
            item.put("majorSources", profile.getMajorSources());
            item.put("titlePatterns", profile.getTitlePatterns());
            item.put("contentPatterns", profile.getContentPatterns());
            item.put("templateMeta", toTemplateMeta(profile.getTemplateMeta()));
            item.put("likelyHitSignals", inferLikelySignals(content, profile));
            output.add(item);
        }
        return output;
    }

    public Map<String, Object> buildGovernanceSummary() {
        List<Map<String, Object>> dbProfiles =
                configPersistenceQueryService.findEnabledPlatformProfiles(PlatformDefaults.PLATFORMS);
        if (!dbProfiles.isEmpty()) {
            return buildGovernanceFromProfiles(dbProfiles);
        }
        List<Map<String, Object>> citedEntries = new ArrayList<>();
        List<Map<String, Object>> pendingRevalidation = new ArrayList<>();
        for (String platform : PlatformDefaults.PLATFORMS) {
            PlatformIntelligenceProperties.PlatformProfile profile = resolve(platform);
            if (profile == null) {
                continue;
            }
            Map<String, Object> cited = new LinkedHashMap<>();
            cited.put("platform", platform);
            cited.put("templateMeta", toTemplateMeta(profile.getTemplateMeta()));
            citedEntries.add(cited);

            if (profile.getTemplateMeta() != null
                    && profile.getTemplateMeta().getConfidenceScore() < REVALIDATION_THRESHOLD) {
                Map<String, Object> pending = new LinkedHashMap<>();
                pending.put("platform", platform);
                pending.put("reason", "confidenceScore below " + REVALIDATION_THRESHOLD);
                pending.put("templateMeta", toTemplateMeta(profile.getTemplateMeta()));
                pendingRevalidation.add(pending);
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("citedTemplateEntries", citedEntries);
        out.put("pendingRevalidationQueue", pendingRevalidation);
        return out;
    }

    private Map<String, Object> buildGovernanceFromProfiles(List<Map<String, Object>> profiles) {
        List<Map<String, Object>> citedEntries = new ArrayList<>();
        List<Map<String, Object>> pendingRevalidation = new ArrayList<>();
        for (Map<String, Object> profile : profiles) {
            Map<String, Object> cited = new LinkedHashMap<>();
            cited.put("platform", profile.get("platform"));
            Object metaObj = profile.get("templateMeta");
            Map<String, Object> meta = new LinkedHashMap<>();
            if (metaObj instanceof Map<?, ?> raw) {
                for (Map.Entry<?, ?> e : raw.entrySet()) {
                    if (e.getKey() instanceof String key) {
                        meta.put(key, e.getValue());
                    }
                }
            }
            cited.put("templateMeta", meta);
            citedEntries.add(cited);
            double confidence = 1.0;
            Object c = meta.get("confidenceScore");
            if (c instanceof Number n) {
                confidence = n.doubleValue();
            }
            if (confidence < REVALIDATION_THRESHOLD) {
                Map<String, Object> pending = new LinkedHashMap<>();
                pending.put("platform", profile.get("platform"));
                pending.put("reason", "confidenceScore below " + REVALIDATION_THRESHOLD);
                pending.put("templateMeta", meta);
                pendingRevalidation.add(pending);
            }
        }
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("citedTemplateEntries", citedEntries);
        out.put("pendingRevalidationQueue", pendingRevalidation);
        return out;
    }

    private PlatformIntelligenceProperties.PlatformProfile resolve(String platform) {
        Map<String, PlatformIntelligenceProperties.PlatformProfile> profiles = properties.getProfiles();
        if (profiles == null || profiles.isEmpty()) {
            return null;
        }
        PlatformIntelligenceProperties.PlatformProfile direct = profiles.get(platform);
        if (direct != null) {
            return direct;
        }
        String lower = platform.toLowerCase(Locale.ROOT);
        for (Map.Entry<String, PlatformIntelligenceProperties.PlatformProfile> e : profiles.entrySet()) {
            if (lower.contains(e.getKey().toLowerCase(Locale.ROOT))) {
                return e.getValue();
            }
        }
        return null;
    }

    private List<String> inferLikelySignals(String content, PlatformIntelligenceProperties.PlatformProfile profile) {
        return inferLikelySignals(content, profile.getTitlePatterns(), profile.getContentPatterns());
    }

    private List<String> inferLikelySignals(String content, List<String> titlePatterns, List<String> contentPatterns) {
        if (content == null || content.isBlank()) {
            return List.of("当前内容为空，建议先补齐标题与正文后再评估命中信号");
        }
        List<String> hints = new ArrayList<>();
        for (String pattern : titlePatterns) {
            if (content.contains(pattern)) {
                hints.add("命中标题特征：" + pattern);
            }
        }
        for (String pattern : contentPatterns) {
            if (content.contains(pattern)) {
                hints.add("命中内容特征：" + pattern);
            }
        }
        if (hints.isEmpty()) {
            hints.add("暂未明显命中该平台高偏好信号，可按推荐逻辑补齐结构和证据链");
        }
        return hints;
    }

    private Map<String, Object> toTemplateMeta(PlatformIntelligenceProperties.TemplateMeta meta) {
        PlatformIntelligenceProperties.TemplateMeta m =
                meta == null ? new PlatformIntelligenceProperties.TemplateMeta() : meta;
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("sampleSize", m.getSampleSize());
        out.put("lastValidatedAt", m.getLastValidatedAt());
        out.put("analyst", m.getAnalyst());
        out.put("confidenceScore", m.getConfidenceScore());
        return out;
    }
}
