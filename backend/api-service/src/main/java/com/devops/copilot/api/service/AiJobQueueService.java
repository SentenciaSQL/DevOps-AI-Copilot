package com.devops.copilot.api.service;

import com.devops.copilot.api.config.AiQueueProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

/**
 * Optional Redis-backed AI execution queue for multi-replica backends.
 * Falls back to caller-provided local executor when mode=local or Redis fails.
 */
@Service
public class AiJobQueueService {

    private static final Logger log = LoggerFactory.getLogger(AiJobQueueService.class);

    private final StringRedisTemplate redis;
    private final AiQueueProperties properties;
    private final ObjectMapper objectMapper;

    public AiJobQueueService(StringRedisTemplate redis, AiQueueProperties properties, ObjectMapper objectMapper) {
        this.redis = redis;
        this.properties = properties;
        this.objectMapper = objectMapper;
    }

    public boolean useRedis() {
        return properties.useRedis();
    }

    public void enqueue(UUID executionId, Map<String, Object> agentRequest) {
        try {
            String payload = objectMapper.writeValueAsString(Map.of(
                    "executionId", executionId.toString(),
                    "agentRequest", agentRequest));
            redis.opsForList().leftPush(properties.getKey(), payload);
            log.info("Enqueued AI execution {} on Redis key {}", executionId, properties.getKey());
        } catch (Exception ex) {
            throw new IllegalStateException("Failed to enqueue AI job: " + ex.getMessage(), ex);
        }
    }

    /**
     * Blocking poll used by the worker loop. Returns null on timeout.
     */
    public JobPayload poll(long timeoutSeconds) {
        try {
            String raw = redis.opsForList().rightPop(properties.getKey(), timeoutSeconds, TimeUnit.SECONDS);
            if (raw == null || raw.isBlank()) {
                return null;
            }
            @SuppressWarnings("unchecked")
            Map<String, Object> map = objectMapper.readValue(raw, Map.class);
            UUID executionId = UUID.fromString(String.valueOf(map.get("executionId")));
            @SuppressWarnings("unchecked")
            Map<String, Object> agentRequest = (Map<String, Object>) map.get("agentRequest");
            return new JobPayload(executionId, agentRequest);
        } catch (Exception ex) {
            log.warn("Redis AI queue poll failed: {}", ex.getMessage());
            return null;
        }
    }

    public record JobPayload(UUID executionId, Map<String, Object> agentRequest) {}
}
