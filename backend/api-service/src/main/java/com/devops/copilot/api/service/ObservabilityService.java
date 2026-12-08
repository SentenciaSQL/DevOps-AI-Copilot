package com.devops.copilot.api.service;

import com.devops.copilot.domain.repository.AiExecutionRepository;
import com.devops.copilot.domain.repository.AuditLogRepository;
import com.devops.copilot.domain.repository.InvestigationRepository;
import com.devops.copilot.domain.repository.McpExecutionRepository;
import com.devops.copilot.domain.repository.McpServerRepository;
import com.devops.copilot.domain.repository.OperationApprovalRepository;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ObservabilityService {

    private final McpServerRepository mcpServerRepository;
    private final McpExecutionRepository mcpExecutionRepository;
    private final AiExecutionRepository aiExecutionRepository;
    private final OperationApprovalRepository approvalRepository;
    private final InvestigationRepository investigationRepository;
    private final AuditLogRepository auditLogRepository;
    private final AuthorizationService authorizationService;
    private final String aiBaseUrl;

    public ObservabilityService(
            McpServerRepository mcpServerRepository,
            McpExecutionRepository mcpExecutionRepository,
            AiExecutionRepository aiExecutionRepository,
            OperationApprovalRepository approvalRepository,
            InvestigationRepository investigationRepository,
            AuditLogRepository auditLogRepository,
            AuthorizationService authorizationService,
            @Value("${devops.ai.base-url:http://localhost:8090}") String aiBaseUrl) {
        this.mcpServerRepository = mcpServerRepository;
        this.mcpExecutionRepository = mcpExecutionRepository;
        this.aiExecutionRepository = aiExecutionRepository;
        this.approvalRepository = approvalRepository;
        this.investigationRepository = investigationRepository;
        this.auditLogRepository = auditLogRepository;
        this.authorizationService = authorizationService;
        this.aiBaseUrl = aiBaseUrl;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> dashboard() {
        authorizationService.requireUser();

        long mcpServers = mcpServerRepository.count();
        long mcpConnected = mcpServerRepository.findAll().stream()
                .filter(server -> "CONNECTED".equals(server.getStatus().name()))
                .count();
        long mcpExecutions = mcpExecutionRepository.count();
        long aiExecutions = aiExecutionRepository.count();
        long pendingApprovals = approvalRepository.findByStatusOrderByCreatedAtDesc(
                        com.devops.copilot.domain.model.OperationApproval.Status.PENDING)
                .size();
        long investigations = investigationRepository.count();
        long auditEvents = auditLogRepository.count();

        Map<String, Object> services = new LinkedHashMap<>();
        services.put("api", Map.of("status", "UP", "checkedAt", OffsetDateTime.now().toString()));
        services.put("ai", Map.of("status", probeAi(), "baseUrl", aiBaseUrl));
        services.put("mcpServers", Map.of("total", mcpServers, "connected", mcpConnected));

        Map<String, Object> metrics = new LinkedHashMap<>();
        metrics.put("mcpExecutions", mcpExecutions);
        metrics.put("aiExecutions", aiExecutions);
        metrics.put("pendingApprovals", pendingApprovals);
        metrics.put("investigations", investigations);
        metrics.put("auditEvents", auditEvents);

        return Map.of(
                "generatedAt", OffsetDateTime.now().toString(),
                "services", services,
                "metrics", metrics,
                "alerts", buildAlerts(mcpConnected, mcpServers, pendingApprovals),
                "prometheusScrape", "/actuator/prometheus",
                "notes", List.of(
                        "Application metrics are exposed at /actuator/prometheus",
                        "Compose includes optional Prometheus/Grafana profiles for local dashboards",
                        "This payload aggregates platform health without inventing live infra telemetry"));
    }

    private List<Map<String, String>> buildAlerts(long connected, long total, long pendingApprovals) {
        List<Map<String, String>> alerts = new java.util.ArrayList<>();
        if (total > 0 && connected == 0) {
            alerts.add(Map.of(
                    "severity", "WARNING",
                    "message", "No MCP servers currently connected"));
        }
        if (pendingApprovals > 0) {
            alerts.add(Map.of(
                    "severity", "INFO",
                    "message", pendingApprovals + " operation approval(s) awaiting review"));
        }
        if (alerts.isEmpty()) {
            alerts.add(Map.of("severity", "OK", "message", "No active platform alerts"));
        }
        return alerts;
    }

    private String probeAi() {
        try {
            var client = org.springframework.web.client.RestClient.create(aiBaseUrl);
            Map<?, ?> body = client.get().uri("/health").retrieve().body(Map.class);
            if (body != null && "UP".equalsIgnoreCase(String.valueOf(body.get("status")))) {
                return "UP";
            }
            return "DEGRADED";
        } catch (Exception ex) {
            return "DOWN";
        }
    }
}
