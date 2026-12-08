package com.devops.copilot.api.dto;

import com.devops.copilot.domain.model.McpExecution;
import com.devops.copilot.domain.model.McpServer;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class McpDtos {

    private McpDtos() {}

    public record McpToolResponse(
            UUID id,
            String name,
            String description,
            boolean readOnly,
            String source) {}

    public record McpServerResponse(
            UUID id,
            String name,
            String kind,
            String transport,
            String endpointOrCommand,
            boolean enabled,
            boolean allowlisted,
            boolean readOnlyDefault,
            boolean hasCredentials,
            Integer maxExecutionsPerMinute,
            String status,
            String lastError,
            OffsetDateTime lastCheckedAt,
            List<McpToolResponse> tools,
            String dataMode) {}

    public record CreateMcpServerRequest(
            @NotBlank String name,
            @NotNull McpServer.Kind kind,
            @NotNull McpServer.TransportType transportType,
            @NotBlank String endpointOrCommand,
            Boolean enabled,
            Boolean allowlisted,
            Boolean readOnlyDefault,
            Integer maxExecutionsPerMinute,
            String credentialsSecret) {}

    public record UpdateMcpServerRequest(
            String name,
            McpServer.TransportType transportType,
            String endpointOrCommand,
            Boolean enabled,
            Boolean allowlisted,
            Boolean readOnlyDefault,
            Integer maxExecutionsPerMinute,
            String credentialsSecret) {}

    public record ConnectionTestResponse(
            UUID serverId,
            boolean success,
            String message,
            String protocolVersion,
            String status) {}

    public record DiscoverToolsResponse(
            UUID serverId,
            boolean success,
            String message,
            List<McpToolResponse> tools) {}

    public record ExecuteToolRequest(Map<String, Object> arguments, Boolean approveMutating) {}

    public record ExecuteToolResponse(
            UUID executionId,
            UUID serverId,
            String toolName,
            String status,
            boolean readOnly,
            long durationMs,
            String responseJson,
            String errorMessage) {}

    public record McpExecutionResponse(
            UUID id,
            UUID serverId,
            String toolName,
            boolean readOnly,
            String status,
            long durationMs,
            String requestJson,
            String responseJson,
            String errorMessage,
            OffsetDateTime startedAt,
            OffsetDateTime finishedAt) {}

    public static McpExecutionResponse fromExecution(McpExecution execution) {
        return new McpExecutionResponse(
                execution.getId(),
                execution.getMcpServerId(),
                execution.getToolName(),
                execution.isReadOnly(),
                execution.getStatus().name(),
                execution.getDurationMs(),
                execution.getRequestJson(),
                execution.getResponseJson(),
                execution.getErrorMessage(),
                execution.getStartedAt(),
                execution.getFinishedAt());
    }
}
