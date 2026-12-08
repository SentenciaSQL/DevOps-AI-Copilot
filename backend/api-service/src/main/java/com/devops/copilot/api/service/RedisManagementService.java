package com.devops.copilot.api.service;

import com.devops.copilot.api.config.AiQueueProperties;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Properties;
import org.springframework.data.redis.connection.RedisConnection;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

@Service
public class RedisManagementService {

    private final StringRedisTemplate redis;
    private final RedisConnectionFactory connectionFactory;
    private final AiQueueProperties queueProperties;

    public RedisManagementService(
            StringRedisTemplate redis,
            RedisConnectionFactory connectionFactory,
            AiQueueProperties queueProperties) {
        this.redis = redis;
        this.connectionFactory = connectionFactory;
        this.queueProperties = queueProperties;
    }

    public Map<String, Object> status() {
        Map<String, Object> out = new LinkedHashMap<>();
        out.put("queueMode", queueProperties.getMode());
        out.put("queueKey", queueProperties.getKey());
        try (RedisConnection connection = connectionFactory.getConnection()) {
            String pong = connection.ping();
            out.put("ping", pong == null ? "PONG" : pong);
            out.put("healthy", true);
            Long depth = redis.opsForList().size(queueProperties.getKey());
            out.put("queueDepth", depth == null ? 0 : depth);
            Properties info = connection.serverCommands().info("memory");
            if (info != null) {
                out.put("usedMemory", info.getProperty("used_memory_human"));
                out.put("maxMemory", info.getProperty("maxmemory_human"));
            }
        } catch (Exception ex) {
            out.put("healthy", false);
            out.put("error", ex.getMessage());
        }
        return out;
    }

    public boolean ping() {
        try (RedisConnection connection = connectionFactory.getConnection()) {
            return connection.ping() != null;
        } catch (Exception ex) {
            return false;
        }
    }
}
