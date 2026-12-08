package com.devops.copilot.api.dto;

import jakarta.validation.constraints.NotBlank;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class AiDtos {

    private AiDtos() {}

    public record StartAiExecutionRequest(
            @NotBlank String prompt,
            String provider,
            String environment,
            UUID projectId,
            UUID mcpServerId,
            List<String> availableTools,
            Map<String, Object> toolArguments) {}

    public record AiExecutionResponse(
            UUID id,
            String status,
            String provider,
            String environment,
            String prompt,
            String responseSummary,
            List<String> findings,
            List<String> recommendations,
            List<Map<String, Object>> toolCalls,
            boolean requiresApproval,
            String errorMessage,
            OffsetDateTime startedAt,
            OffsetDateTime finishedAt) {}

    public record AiExecutionEventResponse(
            UUID id,
            UUID executionId,
            String eventType,
            String payloadJson,
            OffsetDateTime createdAt) {}
}
