package com.devops.copilot.api.dto;

import java.time.OffsetDateTime;
import java.util.Map;
import java.util.UUID;

public final class TenancyDtos {
    private TenancyDtos() {}

    public record OrganizationResponse(
            UUID id, String name, String slug, Map<String, Object> settings, OffsetDateTime createdAt) {}

    public record UpdateOrganizationRequest(String name, Map<String, Object> settings) {}

    public record MemberResponse(UUID userId, String email, String displayName, String role, boolean enabled) {}

    public record InviteRequest(String email, String role) {}

    public record InvitationResponse(
            UUID id, String email, String role, String status, String token, OffsetDateTime createdAt) {}

    public record PlanResponse(
            String code,
            String displayName,
            String description,
            int maxUsers,
            int maxProjects,
            int maxMcpConnections,
            int maxAiExecutionsMonthly,
            int maxAutomations,
            String stripePriceId) {}

    public record SubscriptionResponse(
            String planCode,
            String status,
            String stripeCustomerId,
            String stripeSubscriptionId,
            OffsetDateTime currentPeriodEnd,
            int aiExecutionsUsed,
            Map<String, Object> usage) {}

    public record ChangePlanRequest(String planCode) {}

    public record StripeCheckoutRequest(String successUrl, String cancelUrl) {}

    public record StripeCheckoutResponse(
            String mode, String message, String checkoutUrl, String publishableKeyConfigured) {}
}
