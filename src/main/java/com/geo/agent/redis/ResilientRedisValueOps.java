package com.geo.agent.redis;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import java.time.Duration;
import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

/**
 * Redis 读写的重试 + 熔断包装，避免瞬时故障拖垮线程（见 Azure circuit-breaker / retry 模式）。
 */
@Component
@RequiredArgsConstructor
public class ResilientRedisValueOps {

    private final RedisTemplate<String, Object> redisTemplate;

    @Retry(name = "geoRedis")
    @CircuitBreaker(name = "geoRedis")
    public Object get(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    @Retry(name = "geoRedis")
    @CircuitBreaker(name = "geoRedis")
    public void set(String key, Object value, Duration ttl) {
        redisTemplate.opsForValue().set(key, value, ttl);
    }
}
