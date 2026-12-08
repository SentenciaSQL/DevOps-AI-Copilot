package com.devops.copilot.domain.repository;

import com.devops.copilot.domain.model.AutomationRule;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AutomationRuleRepository extends JpaRepository<AutomationRule, UUID> {
    List<AutomationRule> findByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);
    long countByOrganizationId(UUID organizationId);
    List<AutomationRule> findByOrganizationIdAndEnabledTrueAndTriggerType(UUID organizationId, AutomationRule.TriggerType triggerType);
}
