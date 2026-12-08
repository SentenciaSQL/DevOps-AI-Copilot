package com.devops.copilot.api.dto;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

public final class AutomationDtos {
    private AutomationDtos() {}

    public record AutomationRuleRequest(
            String name,
            String description,
            Boolean enabled,
            String triggerType,
            Map<String, Object> triggerCondition,
            String actionType,
            Map<String, Object> actionConfig,
            UUID projectId,
            UUID mcpServerId,
            String mcpToolName,
            Boolean requireApproval) {}

    public record AutomationRuleResponse(
            UUID id,
            String name,
            String description,
            boolean enabled,
            String triggerType,
            String actionType,
            UUID projectId,
            UUID mcpServerId,
            String mcpToolName,
            boolean requireApproval,
            Map<String, Object> triggerCondition,
            Map<String, Object> actionConfig,
            OffsetDateTime createdAt,
            OffsetDateTime updatedAt) {}

    public record AutomationRunResponse(
            UUID id,
            UUID automationRuleId,
            String status,
            String resultSummary,
            UUID approvalId,
            String errorMessage,
            OffsetDateTime startedAt,
            OffsetDateTime finishedAt) {}

    public record TriggerRequest(Map<String, Object> payload) {}
}
