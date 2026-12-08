package com.devops.copilot.api.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class RcaDtos {
    private RcaDtos() {}

    public record RcaRequest(
            String title,
            String incidentSummary,
            String affectedService,
            String environment,
            UUID projectId,
            UUID mcpServerId,
            String logsEvidence,
            String deploymentEvidence,
            String metricsEvidence,
            String provider) {}

    public record EvidenceItem(String kind, String source, String snippet, boolean confirmed) {}

    public record RcaResponse(
            UUID id,
            String title,
            String status,
            String affectedService,
            String environment,
            String rootCauseSummary,
            List<String> confirmedFindings,
            List<String> hypotheses,
            List<String> recommendations,
            List<EvidenceItem> evidence,
            Integer promptTokens,
            Integer completionTokens,
            Double estimatedCostUsd,
            String dataMode,
            OffsetDateTime createdAt) {}

    public record DeploymentAnalysisRequest(
            String serviceName,
            String environment,
            String currentVersion,
            String previousVersion,
            String changeLog,
            String failureHistory,
            UUID projectId) {}

    public record DeploymentAnalysisResponse(
            UUID id,
            String serviceName,
            String environment,
            String currentVersion,
            String previousVersion,
            String riskLevel,
            String summary,
            List<String> suspiciousChanges,
            List<String> evidence,
            String dataMode,
            OffsetDateTime createdAt) {}

    public record InvestigationSummary(
            UUID id,
            String title,
            String status,
            String affectedService,
            String environment,
            OffsetDateTime createdAt) {}
}
