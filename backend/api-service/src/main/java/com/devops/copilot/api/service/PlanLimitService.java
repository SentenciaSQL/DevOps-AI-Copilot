package com.devops.copilot.api.service;

import com.devops.copilot.domain.model.OrganizationSubscription;
import com.devops.copilot.domain.model.SubscriptionPlan;
import com.devops.copilot.domain.repository.AppUserRepository;
import com.devops.copilot.domain.repository.AutomationRuleRepository;
import com.devops.copilot.domain.repository.McpServerRepository;
import com.devops.copilot.domain.repository.OrganizationSubscriptionRepository;
import com.devops.copilot.domain.repository.ProjectRepository;
import com.devops.copilot.domain.repository.SubscriptionPlanRepository;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class PlanLimitService {

    private final OrganizationSubscriptionRepository subscriptionRepository;
    private final SubscriptionPlanRepository planRepository;
    private final AppUserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final McpServerRepository mcpServerRepository;
    private final AutomationRuleRepository automationRuleRepository;

    public PlanLimitService(
            OrganizationSubscriptionRepository subscriptionRepository,
            SubscriptionPlanRepository planRepository,
            AppUserRepository userRepository,
            ProjectRepository projectRepository,
            McpServerRepository mcpServerRepository,
            AutomationRuleRepository automationRuleRepository) {
        this.subscriptionRepository = subscriptionRepository;
        this.planRepository = planRepository;
        this.userRepository = userRepository;
        this.projectRepository = projectRepository;
        this.mcpServerRepository = mcpServerRepository;
        this.automationRuleRepository = automationRuleRepository;
    }

    @Transactional(readOnly = true)
    public SubscriptionPlan requirePlan(UUID organizationId) {
        OrganizationSubscription sub = subscriptionRepository
                .findByOrganizationId(organizationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Organization has no subscription"));
        return planRepository
                .findByCodeIgnoreCase(sub.getPlanCode())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Unknown plan: " + sub.getPlanCode()));
    }

    @Transactional(readOnly = true)
    public Map<String, Object> usageSnapshot(UUID organizationId) {
        SubscriptionPlan plan = requirePlan(organizationId);
        OrganizationSubscription sub = subscriptionRepository.findByOrganizationId(organizationId).orElseThrow();
        Map<String, Object> usage = new LinkedHashMap<>();
        usage.put("planCode", plan.getCode());
        usage.put("users", Map.of("used", userRepository.countByOrganizationId(organizationId), "max", plan.getMaxUsers()));
        usage.put("projects", Map.of("used", projectRepository.countByOrganizationId(organizationId), "max", plan.getMaxProjects()));
        usage.put(
                "mcpConnections",
                Map.of("used", mcpServerRepository.countByOrganizationId(organizationId), "max", plan.getMaxMcpConnections()));
        usage.put(
                "automations",
                Map.of("used", automationRuleRepository.countByOrganizationId(organizationId), "max", plan.getMaxAutomations()));
        usage.put(
                "aiExecutionsMonthly",
                Map.of("used", sub.getAiExecutionsUsed(), "max", plan.getMaxAiExecutionsMonthly()));
        return usage;
    }

    @Transactional(readOnly = true)
    public void assertCanAddUser(UUID organizationId) {
        SubscriptionPlan plan = requirePlan(organizationId);
        long used = userRepository.countByOrganizationId(organizationId);
        if (used >= plan.getMaxUsers()) {
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED, "User limit reached for plan " + plan.getCode());
        }
    }

    @Transactional(readOnly = true)
    public void assertCanAddProject(UUID organizationId) {
        SubscriptionPlan plan = requirePlan(organizationId);
        if (projectRepository.countByOrganizationId(organizationId) >= plan.getMaxProjects()) {
            throw new ResponseStatusException(HttpStatus.PAYMENT_REQUIRED, "Project limit reached for plan " + plan.getCode());
        }
    }

    @Transactional(readOnly = true)
    public void assertCanAddMcp(UUID organizationId) {
        SubscriptionPlan plan = requirePlan(organizationId);
        if (mcpServerRepository.countByOrganizationId(organizationId) >= plan.getMaxMcpConnections()) {
            throw new ResponseStatusException(
                    HttpStatus.PAYMENT_REQUIRED, "MCP connection limit reached for plan " + plan.getCode());
        }
    }

    @Transactional(readOnly = true)
    public void assertCanAddAutomation(UUID organizationId) {
        SubscriptionPlan plan = requirePlan(organizationId);
        if (automationRuleRepository.countByOrganizationId(organizationId) >= plan.getMaxAutomations()) {
            throw new ResponseStatusException(
                    HttpStatus.PAYMENT_REQUIRED, "Automation limit reached for plan " + plan.getCode());
        }
    }

    @Transactional
    public void assertCanRunAiAndIncrement(UUID organizationId) {
        OrganizationSubscription sub = subscriptionRepository
                .findByOrganizationId(organizationId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.CONFLICT, "Organization has no subscription"));
        SubscriptionPlan plan = requirePlan(organizationId);
        if (sub.getAiExecutionsUsed() >= plan.getMaxAiExecutionsMonthly()) {
            throw new ResponseStatusException(
                    HttpStatus.PAYMENT_REQUIRED, "Monthly AI execution limit reached for plan " + plan.getCode());
        }
        sub.setAiExecutionsUsed(sub.getAiExecutionsUsed() + 1);
        sub.setUpdatedAt(java.time.OffsetDateTime.now());
        subscriptionRepository.save(sub);
    }
}
