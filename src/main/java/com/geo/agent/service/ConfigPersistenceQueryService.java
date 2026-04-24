package com.geo.agent.service;

import com.geo.agent.util.StringUtils;
import java.sql.Date;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;

/**
 * Query configuration assets from RDBMS when datasource is enabled.
 */
@Service
public class ConfigPersistenceQueryService {

    private final JdbcTemplate jdbcTemplate;

    public ConfigPersistenceQueryService(ObjectProvider<JdbcTemplate> jdbcTemplateProvider) {
        this.jdbcTemplate = jdbcTemplateProvider.getIfAvailable();
    }

    public Optional<String> findActiveFrameworkTemplate(String categoryCode) {
        if (jdbcTemplate == null || StringUtils.isBlank(categoryCode)) {
            return Optional.empty();
        }
        String sql = """
                SELECT template_content
                FROM cfg_analysis_framework_template
                WHERE category_code = ?
                  AND template_type = 'framework'
                  AND status = 'ACTIVE'
                ORDER BY version_no DESC
                LIMIT 1
                """;
        List<String> out = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> rs.getString(1),
                categoryCode);
        return out.isEmpty() ? Optional.empty() : Optional.ofNullable(out.get(0));
    }

    public List<Map<String, Object>> findEnabledPlatformProfiles(List<String> platforms) {
        if (jdbcTemplate == null || platforms == null || platforms.isEmpty()) {
            return List.of();
        }
        String placeholders = String.join(",", java.util.Collections.nCopies(platforms.size(), "?"));
        String sql = """
                SELECT p.platform_code,
                       p.display_name,
                       p.sample_size,
                       p.last_validated_at,
                       p.analyst,
                       p.confidence_score,
                       r.rule_type,
                       r.seq_no,
                       r.rule_text
                FROM cfg_platform_profile p
                LEFT JOIN cfg_platform_rule_item r ON r.profile_id = p.id
                WHERE p.enabled = TRUE
                  AND p.platform_code IN (""" + placeholders + ") "
                + "ORDER BY p.platform_code, r.rule_type, r.seq_no";

        Map<String, Map<String, Object>> grouped = new LinkedHashMap<>();
        List<Map<String, Object>> rows = jdbcTemplate.query(
                sql,
                (rs, rowNum) -> {
                    Map<String, Object> row = new LinkedHashMap<>();
                    row.put("platform_code", rs.getString("platform_code"));
                    row.put("display_name", rs.getString("display_name"));
                    row.put("sample_size", rs.getInt("sample_size"));
                    row.put("last_validated_at", rs.getDate("last_validated_at"));
                    row.put("analyst", rs.getString("analyst"));
                    row.put("confidence_score", rs.getDouble("confidence_score"));
                    row.put("rule_type", rs.getString("rule_type"));
                    row.put("rule_text", rs.getString("rule_text"));
                    return row;
                },
                platforms.toArray());
        for (Map<String, Object> row : rows) {
            String code = (String) row.get("platform_code");
            Map<String, Object> profile = grouped.computeIfAbsent(code, key -> initProfileMap(
                    key,
                    (String) row.get("display_name"),
                    (Integer) row.get("sample_size"),
                    (Date) row.get("last_validated_at"),
                    (String) row.get("analyst"),
                    ((Number) row.get("confidence_score")).doubleValue()));
            String ruleType = (String) row.get("rule_type");
            String ruleText = (String) row.get("rule_text");
            if (!StringUtils.isBlank(ruleType) && !StringUtils.isBlank(ruleText)) {
                @SuppressWarnings("unchecked")
                List<String> bucket = (List<String>) profile.get(ruleTypeToKey(ruleType));
                if (bucket != null) {
                    bucket.add(ruleText);
                }
            }
        }
        return new ArrayList<>(grouped.values());
    }

    private Map<String, Object> initProfileMap(
            String platformCode, String displayName, int sampleSize, Date lastValidatedAt, String analyst, double confidenceScore) {
        Map<String, Object> profile = new LinkedHashMap<>();
        profile.put("platform", StringUtils.notBlank(displayName) ? displayName : platformCode);
        profile.put("platformCode", platformCode);
        profile.put("recommendationLogic", new ArrayList<String>());
        profile.put("majorSources", new ArrayList<String>());
        profile.put("titlePatterns", new ArrayList<String>());
        profile.put("contentPatterns", new ArrayList<String>());
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("sampleSize", sampleSize);
        meta.put("lastValidatedAt", lastValidatedAt == null ? "" : lastValidatedAt.toString());
        meta.put("analyst", analyst == null ? "" : analyst);
        meta.put("confidenceScore", confidenceScore);
        profile.put("templateMeta", meta);
        return profile;
    }

    private String ruleTypeToKey(String ruleType) {
        return switch (ruleType) {
            case "RECOMMENDATION_LOGIC" -> "recommendationLogic";
            case "MAJOR_SOURCE" -> "majorSources";
            case "TITLE_PATTERN" -> "titlePatterns";
            case "CONTENT_PATTERN" -> "contentPatterns";
            default -> "";
        };
    }
}
