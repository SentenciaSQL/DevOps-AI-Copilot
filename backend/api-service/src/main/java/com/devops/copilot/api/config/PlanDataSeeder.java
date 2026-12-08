package com.devops.copilot.api.config;

import com.devops.copilot.domain.model.Organization;
import com.devops.copilot.domain.model.OrganizationSubscription;
import com.devops.copilot.domain.model.SubscriptionPlan;
import com.devops.copilot.domain.repository.OrganizationRepository;
import com.devops.copilot.domain.repository.OrganizationSubscriptionRepository;
import com.devops.copilot.domain.repository.SubscriptionPlanRepository;
import java.time.OffsetDateTime;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
@Order(2)
public class PlanDataSeeder implements ApplicationRunner {

    private final SubscriptionPlanRepository planRepository;
    private final OrganizationRepository organizationRepository;
    private final OrganizationSubscriptionRepository subscriptionRepository;

    public PlanDataSeeder(
            SubscriptionPlanRepository planRepository,
            OrganizationRepository organizationRepository,
            OrganizationSubscriptionRepository subscriptionRepository) {
        this.planRepository = planRepository;
        this.organizationRepository = organizationRepository;
        this.subscriptionRepository = subscriptionRepository;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        seedPlan("FREE", "Free", "Starter plan for individuals", 3, 1, 2, 50, 3, null, 1);
        seedPlan("PRO", "Pro", "For professional operators", 10, 5, 10, 500, 20, "price_pro_placeholder", 2);
        seedPlan("TEAM", "Team", "Collaboration for platform teams", 25, 20, 30, 2000, 100, "price_team_placeholder", 3);
        seedPlan(
                "ENTERPRISE",
                "Enterprise",
                "Advanced controls and higher limits",
                200,
                200,
                200,
                20000,
                1000,
                "price_enterprise_placeholder",
                4);

        for (Organization org : organizationRepository.findAll()) {
            if (subscriptionRepository.findByOrganizationId(org.getId()).isEmpty()) {
                OrganizationSubscription sub = new OrganizationSubscription();
                sub.setOrganizationId(org.getId());
                sub.setPlanCode("FREE");
                sub.setStatus(OrganizationSubscription.Status.ACTIVE);
                sub.setAiExecutionsUsed(0);
                sub.setUpdatedAt(OffsetDateTime.now());
                subscriptionRepository.save(sub);
            }
        }
    }

    private void seedPlan(
            String code,
            String name,
            String description,
            int users,
            int projects,
            int mcp,
            int ai,
            int automations,
            String stripePriceId,
            int sortOrder) {
        if (planRepository.findByCodeIgnoreCase(code).isPresent()) {
            return;
        }
        SubscriptionPlan plan = new SubscriptionPlan();
        plan.setCode(code);
        plan.setDisplayName(name);
        plan.setDescription(description);
        plan.setMaxUsers(users);
        plan.setMaxProjects(projects);
        plan.setMaxMcpConnections(mcp);
        plan.setMaxAiExecutionsMonthly(ai);
        plan.setMaxAutomations(automations);
        plan.setStripePriceId(stripePriceId);
        plan.setActive(true);
        plan.setSortOrder(sortOrder);
        planRepository.save(plan);
    }
}
