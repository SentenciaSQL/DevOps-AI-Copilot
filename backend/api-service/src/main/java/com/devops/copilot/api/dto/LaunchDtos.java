package com.devops.copilot.api.dto;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class LaunchDtos {
    private LaunchDtos() {}

    public record OnboardingStatusResponse(
            boolean completed,
            String currentStep,
            List<OnboardingStep> steps,
            UUID firstProjectId,
            Map<String, Object> checklist) {}

    public record OnboardingStep(String id, String title, String description, boolean done, String ctaPath) {}

    public record CompleteStepRequest(String stepId, Map<String, Object> payload) {}

    public record CreateProjectRequest(String name, String description) {}

    public record ProjectResponse(UUID id, String name, String slug, String description, OffsetDateTime createdAt) {}

    public record MarketplaceItem(
            String kind,
            String name,
            String description,
            List<String> capabilities,
            String connectionStatus,
            String configurationInstructions,
            List<McpDtos.McpToolResponse> availableTools,
            UUID connectedServerId,
            String dataMode) {}

    public record AutomationTemplateResponse(
            UUID id,
            String code,
            String name,
            String description,
            String category,
            String triggerType,
            String actionType,
            boolean requireApproval,
            Map<String, Object> triggerCondition,
            Map<String, Object> actionConfig) {}

    public record ApplyTemplateRequest(UUID projectId, UUID mcpServerId, String mcpToolName) {}

    public record AnalyticsEventRequest(String eventName, String category, Map<String, Object> properties) {}

    public record AnalyticsEventResponse(
            UUID id, String eventName, String category, Map<String, Object> properties, OffsetDateTime createdAt) {}

    public record AnalyticsSummaryResponse(
            long eventsLast7Days,
            long aiEventsLast7Days,
            long mcpEventsLast7Days,
            long integrationEventsLast7Days,
            long userActivityLast7Days,
            Map<String, Long> topEvents,
            Map<String, Object> operational) {}
}
