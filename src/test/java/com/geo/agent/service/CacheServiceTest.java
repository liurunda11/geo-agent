package com.geo.agent.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.verify;

import com.geo.agent.model.CacheEntry;
import java.time.Duration;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

@ExtendWith(MockitoExtension.class)
@SuppressWarnings({"null", "unused"})
class CacheServiceTest {

    @Mock
    private RedisTemplate<String, Object> redisTemplate;
    @Mock
    private ValueOperations<String, Object> valueOperations;

    private CacheService cacheService;
    private ConcurrentHashMap<String, Object> redisStore;

    @BeforeEach
    void setUp() {
        cacheService = new CacheService(redisTemplate);
        redisStore = new ConcurrentHashMap<>();
        lenient().when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        lenient().when(valueOperations.get(anyString())).thenAnswer(inv ->
                redisStore.get(Objects.requireNonNull(inv.getArgument(0, String.class))));
        lenient().doAnswer(inv -> {
                    String key = Objects.requireNonNull(inv.getArgument(0, String.class));
                    Object value = Objects.requireNonNull(inv.getArgument(1));
                    Duration ttl = Objects.requireNonNull(inv.getArgument(2, Duration.class));
                    redisStore.put(key, value);
                    return null;
                })
                .when(valueOperations)
                .set(anyString(), any(), any());
    }

    @Test
    void testQueryCachedFramework_hit() {
        CacheEntry entry = new CacheEntry();
        entry.setContent("framework-content");
        redisStore.put("geo:cache:教育硬件:framework:framework", entry);

        String result = cacheService.queryCachedFramework("教育硬件", "framework");

        assertThat(result).isEqualTo("framework-content");
    }

    @Test
    void testQueryCachedFramework_miss() {
        String result = cacheService.queryCachedFramework("unknown", "framework");
        assertThat(result).isNull();
    }

    @Test
    void testSaveFramework() {
        cacheService.saveFramework("教育硬件", "framework", "new-content");

        verify(valueOperations).set(any(String.class), any(Object.class), any(Duration.class));
        assertThat(cacheService.queryCachedFramework("教育硬件", "framework")).isEqualTo("new-content");
    }
}
