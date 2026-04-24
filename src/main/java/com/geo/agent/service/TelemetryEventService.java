package com.geo.agent.service;

import com.geo.agent.dto.request.TelemetryEventRequestDTO;
import java.time.OffsetDateTime;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;
import org.springframework.stereotype.Service;

@Service
public class TelemetryEventService {

    private static final int RECENT_LIMIT = 50;

    private final ConcurrentHashMap<String, AtomicLong> counters = new ConcurrentHashMap<>();
    private final ArrayDeque<Map<String, Object>> recentEvents = new ArrayDeque<>();

    public synchronized void track(TelemetryEventRequestDTO request) {
        counters.computeIfAbsent(request.getEventName(), ignored -> new AtomicLong()).incrementAndGet();
        Map<String, Object> event = new LinkedHashMap<>();
        event.put("eventName", request.getEventName());
        event.put("timestamp", request.getTimestamp() == null ? OffsetDateTime.now().toString() : request.getTimestamp());
        event.put("payload", request.getPayload() == null ? Map.of() : request.getPayload());
        recentEvents.addFirst(event);
        while (recentEvents.size() > RECENT_LIMIT) {
            recentEvents.removeLast();
        }
    }

    public synchronized Map<String, Object> snapshot() {
        Map<String, Object> data = new LinkedHashMap<>();
        Map<String, Long> countMap = new LinkedHashMap<>();
        counters.forEach((k, v) -> countMap.put(k, v.get()));
        data.put("counts", countMap);
        data.put("recentEvents", recentEvents);
        data.put("recentLimit", RECENT_LIMIT);
        return data;
    }

    public synchronized Map<String, Object> kpiSnapshot() {
        Map<String, Long> byStage = new LinkedHashMap<>();
        Map<String, Long> byResult = new LinkedHashMap<>();
        Map<String, Long> byErrorCode = new LinkedHashMap<>();
        List<Long> latencySamples = new ArrayList<>();

        for (Map<String, Object> event : recentEvents) {
            Object payloadObj = event.get("payload");
            if (!(payloadObj instanceof Map<?, ?> payload)) {
                continue;
            }
            count(byStage, asString(payload.get("stage")));
            count(byResult, asString(payload.get("result")));
            count(byErrorCode, asString(payload.get("errorCode")));
            Long latency = asLong(payload.get("latencyMs"));
            if (latency != null && latency >= 0) {
                latencySamples.add(latency);
            }
        }

        latencySamples.sort(Comparator.naturalOrder());
        Map<String, Object> latency = new LinkedHashMap<>();
        latency.put("sampleSize", latencySamples.size());
        latency.put("avgMs", latencySamples.isEmpty() ? null : Math.round(latencySamples.stream().mapToLong(v -> v).average().orElse(0)));
        latency.put("p95Ms", percentile(latencySamples, 0.95));
        latency.put("p99Ms", percentile(latencySamples, 0.99));

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("stageCounts", byStage);
        data.put("resultCounts", byResult);
        data.put("errorCodeCounts", byErrorCode);
        data.put("latency", latency);
        data.put("window", "recent_events_memory_only");
        return data;
    }

    private static void count(Map<String, Long> bucket, String key) {
        if (key == null || key.isBlank()) {
            return;
        }
        bucket.put(key, bucket.getOrDefault(key, 0L) + 1);
    }

    private static String asString(Object value) {
        return value == null ? null : String.valueOf(value);
    }

    private static Long asLong(Object value) {
        if (value instanceof Number number) {
            return number.longValue();
        }
        if (value == null) {
            return null;
        }
        try {
            return Long.parseLong(String.valueOf(value));
        } catch (NumberFormatException ignore) {
            return null;
        }
    }

    private static Long percentile(List<Long> sorted, double ratio) {
        if (sorted.isEmpty()) {
            return null;
        }
        int index = (int) Math.ceil(ratio * sorted.size()) - 1;
        int normalized = Math.max(0, Math.min(index, sorted.size() - 1));
        return sorted.get(normalized);
    }
}
