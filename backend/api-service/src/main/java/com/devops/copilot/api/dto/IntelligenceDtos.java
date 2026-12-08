package com.devops.copilot.api.dto;

import jakarta.validation.constraints.NotBlank;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class IntelligenceDtos {

    private IntelligenceDtos() {}

    public record AnalysisRequest(
            String serviceName,
            String environment,
            String rawEvidence,
            Map<String, Object> context) {}

    public record AnalysisResponse(
            String analysisType,
            String summary,
            List<String> findings,
            List<String> recommendations,
            List<ProposedAction> proposedActions,
            String dataMode) {}

    public record ProposedAction(
            String operationName,
            String description,
            String riskLevel,
            boolean requiresApproval) {}

    public record CreateApprovalRequest(
            UUID executionId,
            UUID mcpServerId,
            @NotBlank String operationName,
            String description,
            String riskLevel,
            Map<String, Object> requestPayload) {}

    public record ApprovalDecisionRequest(String note) {}

    public record ApprovalResponse(
            UUID id,
            UUID executionId,
            UUID mcpServerId,
            String operationName,
            String description,
            String riskLevel,
            String status,
            String requestJson,
            String createdAt,
            String decidedAt) {}
}
