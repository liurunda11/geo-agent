package com.geo.agent.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 可选的 HTTP 层防护：独立配置，与 LLM 凭据无关。
 */
@Data
@ConfigurationProperties(prefix = "geo.api-protection")
public class GeoApiProtectionProperties {

    /** 请求头名称，例如 X-API-Key */
    private String headerName = "X-API-Key";

    /**
     * 非空时，要求请求头与之一致；为空则关闭校验（本地开发默认）。
     */
    private String expectedKey = "";

    /** 0 表示关闭限流 */
    private int rateLimitPerMinute = 0;

    /**
     * true 时使用 Redis 固定窗口计数（多实例共享）；false 时使用进程内 Bucket（单机）。
     */
    private boolean useRedisRateLimit = false;

    /** Redis 限流键前缀 */
    private String rateLimitRedisKeyPrefix = "geo:rl:";

    /** Redis 窗口 TTL（秒），应略大于 60 */
    private int rateLimitWindowSeconds = 90;
}
