package com.devops.copilot.api.service;

import com.devops.copilot.api.dto.TenancyDtos;
import com.devops.copilot.domain.model.AppUser;
import com.devops.copilot.domain.model.OrganizationSubscription;
import com.devops.copilot.domain.model.SubscriptionPlan;
import com.devops.copilot.domain.repository.OrganizationSubscriptionRepository;
import com.devops.copilot.domain.repository.SubscriptionPlanRepository;
import com.devops.copilot.security.UserPrincipal;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Phase 10 subscription + Stripe scaffolding.
 * Plan limits/prices come from DB/config (stripePriceId), not hardcoded business rules.
 */
@Service
public class SubscriptionBillingService {

    private final SubscriptionPlanRepository planRepository;
    private final OrganizationSubscriptionRepository subscriptionRepository;
    private final AuthorizationService authorizationService;
    private final PlanLimitService planLimitService;
    private final AuditService auditService;
    private final boolean stripeEnabled;
    private final String stripePublishableKey;

    public SubscriptionBillingService(
            SubscriptionPlanRepository planRepository,
            OrganizationSubscriptionRepository subscriptionRepository,
            AuthorizationService authorizationService,
            PlanLimitService planLimitService,
            AuditService auditService,
            @Value("${devops.billing.stripe.enabled:false}") boolean stripeEnabled,
            @Value("${devops.billing.stripe.publishable-key:}") String stripePublishableKey) {
        this.planRepository = planRepository;
        this.subscriptionRepository = subscriptionRepository;
        this.authorizationService = authorizationService;
        this.planLimitService = planLimitService;
        this.auditService = auditService;
        this.stripeEnabled = stripeEnabled;
        this.stripePublishableKey = stripePublishableKey;
    }

    @Transactional(readOnly = true)
    public List<TenancyDtos.PlanResponse> listPlans() {
        authorizationService.requireUser();
        return planRepository.findByActiveTrueOrderBySortOrderAsc().stream()
                .map(this::toPlan)
                .toList();
    }

    @Transactional(readOnly = true)
    public TenancyDtos.SubscriptionResponse currentSubscription() {
        UserPrincipal user = authorizationService.requireUser();
        OrganizationSubscription sub = requireSub(user.getOrganizationId());
        return toSub(sub);
    }

    @Transactional
    public TenancyDtos.SubscriptionResponse changePlan(TenancyDtos.ChangePlanRequest request) {
        UserPrincipal user = authorizationService.requireUser();
        authorizationService.requireRole(AppUser.GlobalRole.OWNER, AppUser.GlobalRole.ADMIN);
        SubscriptionPlan plan = planRepository
                .findByCodeIgnoreCase(request.planCode())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown plan"));
        OrganizationSubscription sub = requireSub(user.getOrganizationId());
        sub.setPlanCode(plan.getCode());
        sub.setUpdatedAt(OffsetDateTime.now());
        sub = subscriptionRepository.save(sub);
        auditService.record(
                "SUBSCRIPTION_PLAN_CHANGED",
                "SUBSCRIPTION",
                sub.getId().toString(),
                Map.of("planCode", plan.getCode()));
        return toSub(sub);
    }

    @Transactional
    public TenancyDtos.StripeCheckoutResponse createCheckout(TenancyDtos.StripeCheckoutRequest request) {
        UserPrincipal user = authorizationService.requireUser();
        authorizationService.requireRole(AppUser.GlobalRole.OWNER, AppUser.GlobalRole.ADMIN);
        OrganizationSubscription sub = requireSub(user.getOrganizationId());
        SubscriptionPlan plan = planRepository
                .findByCodeIgnoreCase(sub.getPlanCode())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Plan missing"));

        if (!stripeEnabled) {
            return new TenancyDtos.StripeCheckoutResponse(
                    "SCAFFOLD",
                    "Stripe is not enabled. Set devops.billing.stripe.enabled=true and provide keys/price IDs.",
                    null,
                    stripePublishableKey == null || stripePublishableKey.isBlank() ? "false" : "true");
        }
        if (plan.getStripePriceId() == null || plan.getStripePriceId().isBlank()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT, "Plan " + plan.getCode() + " has no stripePriceId configured");
        }

        // Scaffold only: do not invent a live Stripe session without SDK/credentials.
        String placeholder = "https://checkout.stripe.com/c/pay/scaffold_" + plan.getStripePriceId();
        auditService.record(
                "STRIPE_CHECKOUT_SCAFFOLD",
                "SUBSCRIPTION",
                sub.getId().toString(),
                Map.of(
                        "priceId", plan.getStripePriceId(),
                        "successUrl", String.valueOf(request.successUrl()),
                        "cancelUrl", String.valueOf(request.cancelUrl())));
        return new TenancyDtos.StripeCheckoutResponse(
                "SCAFFOLD",
                "Checkout URL scaffolded from configured stripePriceId (no live Stripe call made).",
                placeholder,
                stripePublishableKey == null || stripePublishableKey.isBlank() ? "false" : "true");
    }

    @Transactional
    public Map<String, Object> handleStripeWebhook(Map<String, Object> event) {
        // Scaffold webhook receiver: persist references when provided, never fabricate payment success.
        String type = String.valueOf(event.getOrDefault("type", "unknown"));
        auditService.record("STRIPE_WEBHOOK_RECEIVED", "BILLING", type, Map.of("keys", event.keySet().toString()));
        if ("customer.subscription.updated".equals(type) || "checkout.session.completed".equals(type)) {
            Object orgId = event.get("organizationId");
            Object customerId = event.get("customerId");
            Object subscriptionId = event.get("subscriptionId");
            if (orgId != null) {
                UUID organizationId = UUID.fromString(String.valueOf(orgId));
                OrganizationSubscription sub = requireSub(organizationId);
                if (customerId != null) {
                    sub.setStripeCustomerId(String.valueOf(customerId));
                }
                if (subscriptionId != null) {
                    sub.setStripeSubscriptionId(String.valueOf(subscriptionId));
                }
                sub.setUpdatedAt(OffsetDateTime.now());
                subscriptionRepository.save(sub);
            }
        }
        return Map.of("received", true, "type", type, "mode", "SCAFFOLD");
    }

    @Transactional
    public void ensureFreeSubscription(UUID organizationId) {
        if (subscriptionRepository.findByOrganizationId(organizationId).isPresent()) {
            return;
        }
        OrganizationSubscription sub = new OrganizationSubscription();
        sub.setOrganizationId(organizationId);
        sub.setPlanCode("FREE");
        sub.setStatus(OrganizationSubscription.Status.ACTIVE);
        sub.setAiExecutionsUsed(0);
        sub.setUpdatedAt(OffsetDateTime.now());
        subscriptionRepository.save(sub);
    }

    private OrganizationSubscription requireSub(UUID organizationId) {
        return subscriptionRepository
                .findByOrganizationId(organizationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "No subscription for organization"));
    }

    private TenancyDtos.PlanResponse toPlan(SubscriptionPlan plan) {
        return new TenancyDtos.PlanResponse(
                plan.getCode(),
                plan.getDisplayName(),
                plan.getDescription(),
                plan.getMaxUsers(),
                plan.getMaxProjects(),
                plan.getMaxMcpConnections(),
                plan.getMaxAiExecutionsMonthly(),
                plan.getMaxAutomations(),
                plan.getStripePriceId());
    }

    private TenancyDtos.SubscriptionResponse toSub(OrganizationSubscription sub) {
        return new TenancyDtos.SubscriptionResponse(
                sub.getPlanCode(),
                sub.getStatus().name(),
                sub.getStripeCustomerId(),
                sub.getStripeSubscriptionId(),
                sub.getCurrentPeriodEnd(),
                sub.getAiExecutionsUsed(),
                planLimitService.usageSnapshot(sub.getOrganizationId()));
    }
}
