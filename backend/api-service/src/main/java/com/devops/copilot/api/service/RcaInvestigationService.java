package com.devops.copilot.api.service;

import com.devops.copilot.api.dto.RcaDtos;
import com.devops.copilot.domain.model.Investigation;
import com.devops.copilot.domain.repository.InvestigationRepository;
import com.devops.copilot.security.UserPrincipal;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.client.RestClient;

/**
 * Phase 7 RCA: correlates provided evidence, optional Python AI enrichment,
 * and persists investigations with confirmed findings vs hypotheses.
 */
@Service
public class RcaInvestigationService {

    private final InvestigationRepository investigationRepository;
    private final AuthorizationService authorizationService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;
    private final RestClient.Builder restClientBuilder;
    private final String aiBaseUrl;

    public RcaInvestigationService(
            InvestigationRepository investigationRepository,
            AuthorizationService authorizationService,
            AuditService auditService,
            ObjectMapper objectMapper,
            RestClient.Builder restClientBuilder,
            @org.springframework.beans.factory.annotation.Value("${devops.ai.base-url:http://localhost:8090}")
                    String aiBaseUrl) {
        this.investigationRepository = investigationRepository;
        this.authorizationService = authorizationService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
        this.restClientBuilder = restClientBuilder;
        this.aiBaseUrl = aiBaseUrl;
    }

    @Transactional
    public RcaDtos.RcaResponse investigate(RcaDtos.RcaRequest request) {
        UserPrincipal user = authorizationService.requireUser();
        authorizationService.requireProjectAccess(request.projectId(),
                com.devops.copilot.domain.model.ProjectMembership.Role.OPERATOR);

        List<RcaDtos.EvidenceItem> evidence = new ArrayList<>();
        List<String> confirmed = new ArrayList<>();
        List<String> hypotheses = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();

        String logs = safe(request.logsEvidence()).toLowerCase(Locale.ROOT);
        String deploy = safe(request.deploymentEvidence()).toLowerCase(Locale.ROOT);
        String metrics = safe(request.metricsEvidence()).toLowerCase(Locale.ROOT);
        String summaryText = safe(request.incidentSummary()).toLowerCase(Locale.ROOT);

        if (!logs.isBlank()) {
            evidence.add(new RcaDtos.EvidenceItem("LOGS", "operator-provided", truncate(request.logsEvidence()), true));
            if (logs.contains("crashloop") || logs.contains("oom") || logs.contains("error")) {
                confirmed.add("Log evidence contains failure signatures (crash/OOM/error).");
            }
        } else {
            evidence.add(new RcaDtos.EvidenceItem("LOGS", "missing", "No logs provided", false));
            hypotheses.add("Insufficient log evidence; attach recent container/application logs.");
        }

        if (!deploy.isBlank()) {
            evidence.add(new RcaDtos.EvidenceItem(
                    "DEPLOYMENT", "operator-provided", truncate(request.deploymentEvidence()), true));
            if (deploy.contains("rollback") || deploy.contains("failed") || deploy.contains("version")) {
                confirmed.add("Deployment history indicates a recent change or failure window.");
            }
        } else {
            hypotheses.add("No deployment history attached; correlate with last release if available.");
        }

        if (!metrics.isBlank()) {
            evidence.add(new RcaDtos.EvidenceItem(
                    "METRICS", "operator-provided", truncate(request.metricsEvidence()), true));
            if (metrics.contains("cpu") || metrics.contains("latency") || metrics.contains("5xx")) {
                confirmed.add("Metrics show resource or error-rate pressure around the incident.");
            }
        }

        if (summaryText.contains("config") || logs.contains("configmap") || logs.contains("secret")) {
            confirmed.add("Configuration/secret mismatch is a confirmed candidate based on evidence keywords.");
            recommendations.add("Compare ConfigMap/Secret keys with the last healthy revision.");
        }

        if (confirmed.isEmpty() && hypotheses.isEmpty()) {
            hypotheses.add("Evidence is too thin for a confirmed root cause.");
            recommendations.add("Collect logs, last deployment diff, and key RED metrics before remediating.");
        } else {
            recommendations.add("Validate hypotheses against live MCP tools before any mutating action.");
            recommendations.add("Any production remediation requires an approved OperationApproval.");
        }

        // Optional AI enrichment — treat model output as hypothesis only.
        Map<String, Object> aiUsage = Map.of();
        try {
            Map<String, Object> body = new LinkedHashMap<>();
            body.put("incidentSummary", request.incidentSummary());
            body.put("affectedService", request.affectedService());
            body.put("logsEvidence", request.logsEvidence());
            body.put("deploymentEvidence", request.deploymentEvidence());
            body.put("metricsEvidence", request.metricsEvidence());
            body.put("provider", request.provider() == null ? "openai" : request.provider());

            @SuppressWarnings("unchecked")
            Map<String, Object> ai = restClientBuilder
                    .baseUrl(aiBaseUrl)
                    .build()
                    .post()
                    .uri("/v1/ai/rca")
                    .body(body)
                    .retrieve()
                    .body(Map.class);
            if (ai != null) {
                Object hy = ai.get("hypotheses");
                if (hy instanceof List<?> list) {
                    for (Object item : list) {
                        hypotheses.add(String.valueOf(item) + " [AI hypothesis]");
                    }
                }
                Object rec = ai.get("recommendations");
                if (rec instanceof List<?> list) {
                    for (Object item : list) {
                        recommendations.add(String.valueOf(item));
                    }
                }
                Map<String, Object> usage = new LinkedHashMap<>();
                usage.put("promptTokens", ai.get("promptTokens") == null ? 0 : ai.get("promptTokens"));
                usage.put("completionTokens", ai.get("completionTokens") == null ? 0 : ai.get("completionTokens"));
                usage.put("estimatedCostUsd", ai.get("estimatedCostUsd") == null ? 0 : ai.get("estimatedCostUsd"));
                usage.put(
                        "providerMode",
                        String.valueOf(ai.get("providerMode") == null ? "FALLBACK" : ai.get("providerMode")));
                aiUsage = usage;
            }
        } catch (Exception ex) {
            hypotheses.add("AI enrichment unavailable (" + ex.getMessage() + "); continuing with evidence heuristics.");
            evidence.add(new RcaDtos.EvidenceItem("AI", "python-service", "RCA enrichment failed: " + ex.getMessage(), false));
        }

        String rootCause = confirmed.isEmpty()
                ? "No confirmed root cause yet — hypotheses only."
                : "Likely root cause based on confirmed evidence: " + confirmed.get(0);

        Investigation investigation = new Investigation();
        investigation.setOrganizationId(user.getOrganizationId());
        investigation.setProjectId(request.projectId());
        investigation.setCreatedByUserId(user.getId());
        investigation.setTitle(request.title() == null || request.title().isBlank()
                ? "Investigation: " + safe(request.affectedService())
                : request.title().trim());
        investigation.setIncidentSummary(safe(request.incidentSummary()));
        investigation.setAffectedService(request.affectedService());
        investigation.setEnvironment(request.environment());
        investigation.setStatus(confirmed.isEmpty()
                ? Investigation.Status.INSUFFICIENT_EVIDENCE
                : Investigation.Status.IN_PROGRESS);
        investigation.setRootCauseSummary(rootCause);
        investigation.setHypothesisJson(writeJson(hypotheses));
        investigation.setConfirmedFindingsJson(writeJson(confirmed));
        investigation.setRecommendationsJson(writeJson(recommendations));
        investigation.setEvidenceJson(writeJson(evidence));
        investigation.setPromptTokens(asInt(aiUsage.get("promptTokens")));
        investigation.setCompletionTokens(asInt(aiUsage.get("completionTokens")));
        investigation.setEstimatedCostUsd(asDouble(aiUsage.get("estimatedCostUsd")));
        investigation.setUpdatedAt(OffsetDateTime.now());
        investigation = investigationRepository.save(investigation);

        auditService.record(
                "RCA_INVESTIGATION_CREATED",
                "INVESTIGATION",
                investigation.getId().toString(),
                Map.of(
                        "service", String.valueOf(request.affectedService()),
                        "confirmedCount", confirmed.size(),
                        "hypothesisCount", hypotheses.size()));

        return toResponse(investigation, evidence);
    }

    @Transactional(readOnly = true)
    public List<RcaDtos.InvestigationSummary> list() {
        authorizationService.requireUser();
        return investigationRepository.findTop50ByOrderByCreatedAtDesc().stream()
                .map(item -> new RcaDtos.InvestigationSummary(
                        item.getId(),
                        item.getTitle(),
                        item.getStatus().name(),
                        item.getAffectedService(),
                        item.getEnvironment(),
                        item.getCreatedAt()))
                .toList();
    }

    @Transactional(readOnly = true)
    public RcaDtos.RcaResponse get(UUID id) {
        authorizationService.requireUser();
        Investigation investigation = investigationRepository
                .findById(id)
                .orElseThrow(() -> new org.springframework.web.server.ResponseStatusException(
                        org.springframework.http.HttpStatus.NOT_FOUND, "Investigation not found"));
        return toResponse(investigation, readEvidence(investigation.getEvidenceJson()));
    }

    @Transactional(readOnly = true)
    public List<RcaDtos.InvestigationSummary> related(String service) {
        authorizationService.requireUser();
        return investigationRepository
                .findTop20ByAffectedServiceIgnoreCaseOrderByCreatedAtDesc(service == null ? "" : service)
                .stream()
                .map(item -> new RcaDtos.InvestigationSummary(
                        item.getId(),
                        item.getTitle(),
                        item.getStatus().name(),
                        item.getAffectedService(),
                        item.getEnvironment(),
                        item.getCreatedAt()))
                .toList();
    }

    private RcaDtos.RcaResponse toResponse(Investigation investigation, List<RcaDtos.EvidenceItem> evidence) {
        return new RcaDtos.RcaResponse(
                investigation.getId(),
                investigation.getTitle(),
                investigation.getStatus().name(),
                investigation.getAffectedService(),
                investigation.getEnvironment(),
                investigation.getRootCauseSummary(),
                readStringList(investigation.getConfirmedFindingsJson()),
                readStringList(investigation.getHypothesisJson()),
                readStringList(investigation.getRecommendationsJson()),
                evidence,
                investigation.getPromptTokens(),
                investigation.getCompletionTokens(),
                investigation.getEstimatedCostUsd(),
                evidence.stream().anyMatch(RcaDtos.EvidenceItem::confirmed)
                        ? "EVIDENCE_BACKED"
                        : "INSUFFICIENT_EVIDENCE",
                investigation.getCreatedAt());
    }

    private List<String> readStringList(String json) {
        try {
            if (json == null || json.isBlank()) {
                return List.of();
            }
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }

    private List<RcaDtos.EvidenceItem> readEvidence(String json) {
        try {
            if (json == null || json.isBlank()) {
                return List.of();
            }
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return List.of();
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value);
        } catch (Exception ex) {
            return "[]";
        }
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static String truncate(String value) {
        if (value == null) {
            return "";
        }
        return value.length() <= 400 ? value : value.substring(0, 400) + "…";
    }

    private static Integer asInt(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return value == null ? null : Integer.parseInt(String.valueOf(value));
        } catch (Exception ex) {
            return null;
        }
    }

    private static Double asDouble(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return value == null ? null : Double.parseDouble(String.valueOf(value));
        } catch (Exception ex) {
            return null;
        }
    }
}
