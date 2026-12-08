package com.devops.copilot.api.service;

import com.devops.copilot.api.dto.RcaDtos;
import com.devops.copilot.domain.model.DeploymentAnalysis;
import com.devops.copilot.domain.model.ProjectMembership;
import com.devops.copilot.domain.repository.DeploymentAnalysisRepository;
import com.devops.copilot.security.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DeploymentAnalysisService {

    private final DeploymentAnalysisRepository repository;
    private final AuthorizationService authorizationService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public DeploymentAnalysisService(
            DeploymentAnalysisRepository repository,
            AuthorizationService authorizationService,
            AuditService auditService,
            ObjectMapper objectMapper) {
        this.repository = repository;
        this.authorizationService = authorizationService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional
    public RcaDtos.DeploymentAnalysisResponse analyze(RcaDtos.DeploymentAnalysisRequest request) {
        UserPrincipal user = authorizationService.requireUser();
        authorizationService.requireProjectAccess(request.projectId(), ProjectMembership.Role.OPERATOR);

        String changeLog = safe(request.changeLog()).toLowerCase(Locale.ROOT);
        String failures = safe(request.failureHistory()).toLowerCase(Locale.ROOT);
        List<String> suspicious = new ArrayList<>();
        List<String> evidence = new ArrayList<>();

        if (!safe(request.changeLog()).isBlank()) {
            evidence.add("Change log provided (" + request.changeLog().length() + " chars)");
        } else {
            evidence.add("No change log provided — risk assessment is incomplete");
        }
        if (!safe(request.failureHistory()).isBlank()) {
            evidence.add("Prior failure history provided");
        }

        if (changeLog.contains("migration") || changeLog.contains("schema")) {
            suspicious.add("Database migration detected in change set");
        }
        if (changeLog.contains("timeout") || changeLog.contains("retry") || changeLog.contains("circuit")) {
            suspicious.add("Resilience/timeout configuration changed");
        }
        if (changeLog.contains("secret") || changeLog.contains("credential") || changeLog.contains("token")) {
            suspicious.add("Secret/credential related changes present");
        }
        if (failures.contains("failed") || failures.contains("rollback")) {
            suspicious.add("Recent deployment failures/rollbacks in history");
        }
        if (request.currentVersion() != null
                && request.previousVersion() != null
                && request.currentVersion().equals(request.previousVersion())) {
            suspicious.add("Current and previous versions are identical — verify promotion pipeline");
        }

        DeploymentAnalysis.RiskLevel risk = DeploymentAnalysis.RiskLevel.LOW;
        if (suspicious.size() >= 3 || failures.contains("prod")) {
            risk = DeploymentAnalysis.RiskLevel.CRITICAL;
        } else if (suspicious.size() == 2) {
            risk = DeploymentAnalysis.RiskLevel.HIGH;
        } else if (suspicious.size() == 1) {
            risk = DeploymentAnalysis.RiskLevel.MEDIUM;
        }

        String summary = "Deployment risk for "
                + safe(request.serviceName())
                + " in "
                + safe(request.environment())
                + " assessed as "
                + risk.name()
                + " from provided evidence only (no invented infrastructure state).";

        DeploymentAnalysis analysis = new DeploymentAnalysis();
        analysis.setOrganizationId(user.getOrganizationId());
        analysis.setProjectId(request.projectId());
        analysis.setServiceName(request.serviceName());
        analysis.setEnvironment(request.environment());
        analysis.setCurrentVersion(request.currentVersion());
        analysis.setPreviousVersion(request.previousVersion());
        analysis.setRiskLevel(risk);
        analysis.setSummary(summary);
        analysis.setCreatedByUserId(user.getId());
        try {
            analysis.setSuspiciousChangesJson(objectMapper.writeValueAsString(suspicious));
            analysis.setEvidenceJson(objectMapper.writeValueAsString(evidence));
        } catch (Exception ex) {
            analysis.setSuspiciousChangesJson("[]");
            analysis.setEvidenceJson("[]");
        }
        analysis = repository.save(analysis);

        auditService.record(
                "DEPLOYMENT_ANALYZED",
                "DEPLOYMENT_ANALYSIS",
                analysis.getId().toString(),
                Map.of("risk", risk.name(), "service", String.valueOf(request.serviceName())));

        return new RcaDtos.DeploymentAnalysisResponse(
                analysis.getId(),
                analysis.getServiceName(),
                analysis.getEnvironment(),
                analysis.getCurrentVersion(),
                analysis.getPreviousVersion(),
                analysis.getRiskLevel().name(),
                analysis.getSummary(),
                suspicious,
                evidence,
                evidence.stream().anyMatch(item -> item.startsWith("No change"))
                        ? "INSUFFICIENT_EVIDENCE"
                        : "EVIDENCE_BACKED",
                analysis.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<RcaDtos.DeploymentAnalysisResponse> list() {
        authorizationService.requireUser();
        return repository.findTop50ByOrderByCreatedAtDesc().stream()
                .map(item -> new RcaDtos.DeploymentAnalysisResponse(
                        item.getId(),
                        item.getServiceName(),
                        item.getEnvironment(),
                        item.getCurrentVersion(),
                        item.getPreviousVersion(),
                        item.getRiskLevel().name(),
                        item.getSummary(),
                        readList(item.getSuspiciousChangesJson()),
                        readList(item.getEvidenceJson()),
                        "STORED",
                        item.getCreatedAt()))
                .toList();
    }

    private List<String> readList(String json) {
        try {
            if (json == null || json.isBlank()) {
                return List.of();
            }
            return objectMapper.readValue(json, objectMapper.getTypeFactory().constructCollectionType(List.class, String.class));
        } catch (Exception ex) {
            return List.of();
        }
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
