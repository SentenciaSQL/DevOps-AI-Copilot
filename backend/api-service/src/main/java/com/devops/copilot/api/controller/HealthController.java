package com.devops.copilot.api.controller;

import com.devops.copilot.api.service.RedisManagementService;
import java.util.LinkedHashMap;
import java.util.Map;
import javax.sql.DataSource;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1")
public class HealthController {

    private final DataSource dataSource;
    private final RedisManagementService redisManagementService;

    public HealthController(DataSource dataSource, RedisManagementService redisManagementService) {
        this.dataSource = dataSource;
        this.redisManagementService = redisManagementService;
    }

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP", "service", "devops-ai-copilot-api");
    }

    @GetMapping("/health/ready")
    public ResponseEntity<Map<String, Object>> ready() {
        Map<String, Object> checks = new LinkedHashMap<>();
        boolean dbOk = false;
        try (var conn = dataSource.getConnection()) {
            dbOk = conn.isValid(2);
        } catch (Exception ex) {
            checks.put("databaseError", ex.getMessage());
        }
        boolean redisOk = redisManagementService.ping();
        checks.put("database", dbOk ? "UP" : "DOWN");
        checks.put("redis", redisOk ? "UP" : "DOWN");
        boolean ready = dbOk && redisOk;
        checks.put("status", ready ? "UP" : "DOWN");
        checks.put("service", "devops-ai-copilot-api");
        return ResponseEntity.status(ready ? HttpStatus.OK : HttpStatus.SERVICE_UNAVAILABLE).body(checks);
    }
}
