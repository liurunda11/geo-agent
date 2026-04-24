package com.geo.agent.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.geo.agent.common.Result;
import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.Arrays;
import com.geo.agent.redis.RedisWindowRateLimiter;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.lang.NonNull;
import org.springframework.lang.Nullable;
import org.springframework.web.filter.OncePerRequestFilter;

/**
 * /api/geo 下的可选 API Key 与限流（进程内令牌桶或 Redis 窗口计数）。
 */
@RequiredArgsConstructor
public class GeoApiProtectionFilter extends OncePerRequestFilter {

    private final GeoApiProtectionProperties properties;
    private final ObjectMapper objectMapper;
    @Nullable
    private final RedisWindowRateLimiter redisWindowRateLimiter;
    private final Map<String, Bucket> rateBuckets = new ConcurrentHashMap<>();

    @Override
    protected boolean shouldNotFilter(@NonNull HttpServletRequest request) {
        String path = request.getRequestURI();
        String ctx = request.getContextPath();
        String prefix = (ctx == null ? "" : ctx) + "/api/geo";
        return path == null || !path.startsWith(prefix);
    }

    @Override
    protected void doFilterInternal(
            @NonNull HttpServletRequest request,
            @NonNull HttpServletResponse response,
            @NonNull FilterChain filterChain)
            throws ServletException, IOException {
        if (!passesApiKey(request)) {
            writeJson(response, HttpStatus.UNAUTHORIZED.value(), Result.error(401, "invalid or missing API key"));
            return;
        }
        if (!passesRateLimit(request)) {
            writeJson(response, HttpStatus.TOO_MANY_REQUESTS.value(), Result.error(429, "rate limit exceeded"));
            return;
        }
        filterChain.doFilter(request, response);
    }

    private boolean passesApiKey(HttpServletRequest request) {
        String expected = properties.getExpectedKey();
        if (expected == null || expected.isBlank()) {
            return true;
        }
        String headerName = properties.getHeaderName() == null || properties.getHeaderName().isBlank()
                ? "X-API-Key"
                : properties.getHeaderName();
        String provided = request.getHeader(headerName);
        if (provided == null) {
            provided = "";
        }
        return constantTimeEquals(provided, expected);
    }

    private static boolean constantTimeEquals(String a, String b) {
        byte[] left = a.getBytes(StandardCharsets.UTF_8);
        byte[] right = b.getBytes(StandardCharsets.UTF_8);
        if (left.length != right.length) {
            MessageDigest.isEqual(left, left);
            return false;
        }
        return MessageDigest.isEqual(left, right);
    }

    private boolean passesRateLimit(HttpServletRequest request) {
        int perMinute = properties.getRateLimitPerMinute();
        if (perMinute <= 0) {
            return true;
        }
        String clientKey = clientKey(request);
        if (properties.isUseRedisRateLimit() && redisWindowRateLimiter != null) {
            String key = RedisWindowRateLimiter.minuteWindowKey(
                    properties.getRateLimitRedisKeyPrefix(), clientKey);
            return redisWindowRateLimiter.allow(
                    key, perMinute, Math.max(60, properties.getRateLimitWindowSeconds()));
        }
        Bucket bucket = rateBuckets.computeIfAbsent(
                clientKey,
                k -> Bucket.builder()
                        .addLimit(Bandwidth.simple(perMinute, Duration.ofMinutes(1)))
                        .build());
        return bucket.tryConsume(1);
    }

    private static String clientKey(HttpServletRequest request) {
        String forwarded = request.getHeader("X-Forwarded-For");
        if (forwarded != null && !forwarded.isBlank()) {
            return Arrays.stream(forwarded.split(","))
                    .map(String::trim)
                    .filter(s -> !s.isEmpty())
                    .findFirst()
                    .orElse(request.getRemoteAddr());
        }
        String addr = request.getRemoteAddr();
        return addr == null ? "unknown" : addr;
    }

    private void writeJson(HttpServletResponse response, int status, Result<?> body) throws IOException {
        response.setStatus(status);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        objectMapper.writeValue(response.getWriter(), body);
    }
}
