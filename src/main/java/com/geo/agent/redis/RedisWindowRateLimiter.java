package com.geo.agent.redis;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.data.redis.core.script.RedisScript;
import org.springframework.stereotype.Component;

/**
 * 固定窗口计数限流（Redis INCR + EXPIRE），多实例共享配额。
 * 参考：<a href="https://redis.io/docs/latest/develop/use/patterns/rate-limiting/">Redis rate limiting</a>
 */
@Component
@ConditionalOnProperty(prefix = "geo.api-protection", name = "use-redis-rate-limit", havingValue = "true")
@Slf4j
@RequiredArgsConstructor
public class RedisWindowRateLimiter {

    private static final RedisScript<Long> INCR_EXPIRE = new DefaultRedisScript<>(
            """
                    local c = redis.call('INCR', KEYS[1])
                    if c == 1 then redis.call('EXPIRE', KEYS[1], tonumber(ARGV[1])) end
                    return c
                    """,
            Long.class);

    private final RedisTemplate<String, Object> redisTemplate;

    /**
     * @param redisKey   完整 Redis 键
     * @param maxPerWindow 窗口内允许的最大请求数
     * @param windowSeconds 窗口长度（秒），应 ≥ 60 以覆盖「每分钟」语义
     */
    public boolean allow(String redisKey, int maxPerWindow, int windowSeconds) {
        try {
            List<String> keys = Collections.singletonList(redisKey);
            Long count = redisTemplate.execute(INCR_EXPIRE, keys, String.valueOf(windowSeconds));
            return count != null && count <= maxPerWindow;
        } catch (Exception e) {
            log.warn("Redis rate limiter error, fail-open: {}", e.getMessage());
            return true;
        }
    }

    /** 按当前分钟构造窗口键，便于「每分钟 N 次」配置。 */
    public static String minuteWindowKey(String prefix, String clientKey) {
        long minute = Instant.now().getEpochSecond() / 60;
        return prefix + clientKey + ":" + minute;
    }
}
