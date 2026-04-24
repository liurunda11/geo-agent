package com.geo.agent.service;

import com.geo.agent.model.CacheEntry;
import com.github.benmanes.caffeine.cache.Cache;
import com.github.benmanes.caffeine.cache.Caffeine;
import com.github.benmanes.caffeine.cache.stats.CacheStats;
import dev.langchain4j.agent.tool.Tool;
import jakarta.annotation.PostConstruct;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;

@Service
@Slf4j
@RequiredArgsConstructor
/**
 * 参考框架缓存服务（本地缓存 + Redis）。
 *
 * 职责：
 * - 提供模板读写、命中回填与默认模板初始化。
 * 输入：
 * - 品类、类型、平台与模板内容。
 * 输出：
 * - 可复用模板内容和缓存命中统计更新。
 * 边界：
 * - 不负责生成模板内容，仅负责存取和复用。
 */
public class CacheService {

    private static final String CACHE_PREFIX = "geo:cache:";
    private static final Duration DEFAULT_TTL = Duration.ofDays(7);
    private static final long LOCAL_MAX_ENTRIES = 2000;

    private final RedisTemplate<String, Object> redisTemplate;
    private final Cache<String, CacheEntry> localCache = Caffeine.newBuilder()
            .maximumSize(LOCAL_MAX_ENTRIES)
            .recordStats()
            .build();

    /**
     * 本地缓存指标（供运维或自建监控采集，不对外暴露业务 API）。
     */
    public Map<String, Object> localStatsSnapshot() {
        CacheStats stats = localCache.stats();
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("estimatedSize", localCache.estimatedSize());
        m.put("hitCount", stats.hitCount());
        m.put("missCount", stats.missCount());
        m.put("loadSuccessCount", stats.loadSuccessCount());
        m.put("evictionCount", stats.evictionCount());
        m.put("hitRateApprox", round3(stats.hitRate()));
        return m;
    }

    private static Double round3(double v) {
        return Math.round(v * 1000.0) / 1000.0;
    }

    /**
     * 职责：查询品类 + 问题类型对应的框架模板。
     * 输入：category、problemType。
     * 输出：模板文本，未命中返回 null。
     * 边界：不兜底生成新模板。
     */
    @Tool("知识库查询 - 根据品类和问题类型查找参考框架")
    public String queryCachedFramework(String category, String problemType) {
        String key = buildKey(category, problemType, "framework");
        return getFromCache(key);
    }

    /**
     * 职责：查询品类 + 平台对应的建议模板。
     * 输入：category、platform。
     * 输出：模板文本，未命中返回 null。
     * 边界：不触发外部分析生成。
     */
    @Tool("获取优化建议模板")
    public String queryCachedSuggestion(String category, String platform) {
        String key = buildKey(category, platform, "suggestion");
        return getFromCache(key);
    }

    /**
     * 职责：保存分析框架模板。
     * 输入：category、type、content。
     * 输出：无（写入缓存）。
     * 边界：不做模板质量评估。
     */
    public void saveFramework(String category, String type, String content) {
        String key = buildKey(category, type, "framework");
        saveToCache(key, category, "framework", content);
    }

    /**
     * 职责：保存平台建议模板。
     * 输入：category、platform、content。
     * 输出：无（写入缓存）。
     * 边界：不做平台规范校验。
     */
    public void saveSuggestion(String category, String platform, String content) {
        String key = buildKey(category, platform, "suggestion");
        saveToCache(key, category, "suggestion", content);
    }

    private String buildKey(String... parts) {
        return CACHE_PREFIX + String.join(":", parts);
    }

    private String getFromCache(String key) {
        CacheEntry local = localCache.getIfPresent(key);
        if (local != null) {
            local.setUsageCount(local.getUsageCount() + 1);
            local.setUpdatedAt(LocalDateTime.now());
            log.info("Local cache hit: {}", key);
            return local.getContent();
        }
        try {
            Object value = redisTemplate.opsForValue().get(Objects.requireNonNull(key));
            if (value instanceof CacheEntry entry) {
                entry.setUsageCount(entry.getUsageCount() + 1);
                entry.setUpdatedAt(LocalDateTime.now());
                localCache.put(key, entry);
                redisTemplate.opsForValue().set(
                        Objects.requireNonNull(key),
                        entry,
                        Objects.requireNonNull(DEFAULT_TTL));
                log.info("Redis cache hit: {}", key);
                return entry.getContent();
            }
        } catch (Exception e) {
            log.warn("Cache query failed: {}", e.getMessage());
        }
        return null;
    }

    private void saveToCache(String key, String category, String type, String content) {
        CacheEntry entry = new CacheEntry();
        entry.setKey(key);
        entry.setCategory(category);
        entry.setType(type);
        entry.setContent(content);
        entry.setCreatedAt(LocalDateTime.now());
        entry.setUpdatedAt(LocalDateTime.now());
        entry.setUsageCount(1);
        entry.setTags(List.of(category, type));
        try {
            redisTemplate.opsForValue().set(
                    Objects.requireNonNull(key),
                    entry,
                    Objects.requireNonNull(DEFAULT_TTL));
            localCache.put(key, entry);
            log.info("Cached: {}", key);
        } catch (Exception e) {
            log.warn("Cache save failed: {}", e.getMessage());
        }
    }

    /**
     * 职责：初始化默认模板，保障冷启动可用性。
     * 输入：内置默认模板常量。
     * 输出：预热后的本地/Redis 缓存数据。
     * 边界：不覆盖业务运行期沉淀的高级模板。
     */
    @PostConstruct
    public void initDefaultTemplates() {
        saveToCache(CACHE_PREFIX + "教育硬件:framework:framework",
                "教育硬件", "framework",
                "5维度分析：问答匹配度、结构化程度、引用权威性、实体完整性、语义覆盖面");

        saveToCache(CACHE_PREFIX + "教育硬件:suggestion:perplexity",
                "教育硬件", "suggestion",
                "强调时效性、数据来源、更新时间、权威引用");

        saveToCache(CACHE_PREFIX + "数码:framework:framework",
                "数码", "framework",
                "5维度分析+竞品对比+场景化表达");
    }
}
