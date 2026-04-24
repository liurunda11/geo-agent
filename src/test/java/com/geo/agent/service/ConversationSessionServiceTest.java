package com.geo.agent.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

import com.geo.agent.model.ConversationSession;
import com.geo.agent.redis.ResilientRedisValueOps;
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
class ConversationSessionServiceTest {

    @Mock
    private RedisTemplate<String, Object> redisTemplate;
    @Mock
    private ValueOperations<String, Object> valueOperations;

    private ConversationSessionService sessionService;
    private ConcurrentHashMap<String, Object> store;

    @BeforeEach
    void setUp() {
        ResilientRedisValueOps resilient = new ResilientRedisValueOps(redisTemplate);
        sessionService = new ConversationSessionService(resilient);
        store = new ConcurrentHashMap<>();
        when(redisTemplate.opsForValue()).thenReturn(valueOperations);
        when(valueOperations.get(anyString())).thenAnswer(inv ->
                store.get(Objects.requireNonNull(inv.getArgument(0, String.class))));
        org.mockito.Mockito.doAnswer(inv -> {
                    String key = Objects.requireNonNull(inv.getArgument(0, String.class));
                    Object value = Objects.requireNonNull(inv.getArgument(1));
                    Duration ttl = Objects.requireNonNull(inv.getArgument(2, Duration.class));
                    store.put(key, value);
                    return null;
                })
                .when(valueOperations)
                .set(anyString(), any(), any());
    }

    @Test
    void testGetOrCreate_newSession() {
        ConversationSession session = sessionService.getOrCreate("s-new");

        assertThat(session).isNotNull();
        assertThat(session.getSessionId()).isEqualTo("s-new");
        assertThat(session.getCreatedAt()).isNotNull();
    }

    @Test
    void testGetOrCreate_existingSession() {
        ConversationSession existing = new ConversationSession();
        existing.setSessionId("s-old");
        sessionService.save(existing);

        ConversationSession loaded = sessionService.getOrCreate("s-old");
        assertThat(loaded.getSessionId()).isEqualTo("s-old");
    }

    @Test
    void testAddHistory() {
        sessionService.addHistory("s-h1", "user", "hello");
        sessionService.addHistory("s-h1", "assistant", "world");

        ConversationSession session = sessionService.get("s-h1");
        assertThat(session).isNotNull();
        assertThat(session.getHistory()).hasSize(2);
        assertThat(session.getHistory().get(0).getRole()).isEqualTo("user");
    }

    @Test
    void testGetHistory() {
        sessionService.addHistory("s-h2", "user", "msg1");
        sessionService.addHistory("s-h2", "assistant", "msg2");

        assertThat(sessionService.getHistory("s-h2")).hasSize(2);
        assertThat(sessionService.getHistory("missing")).isEmpty();
    }

    @Test
    void testAddHistoryBatch() {
        sessionService.addHistoryBatch(
                "s-batch",
                new ConversationSession.ChatMessage("user", "a"),
                new ConversationSession.ChatMessage("assistant", "b"));

        assertThat(sessionService.getHistory("s-batch")).hasSize(2);
        assertThat(sessionService.getHistory("s-batch").get(1).getRole()).isEqualTo("assistant");
    }
}
