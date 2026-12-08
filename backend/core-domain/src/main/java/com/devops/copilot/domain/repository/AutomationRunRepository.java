package com.devops.copilot.domain.repository;

import com.devops.copilot.domain.model.AutomationRun;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AutomationRunRepository extends JpaRepository<AutomationRun, UUID> {
    List<AutomationRun> findTop50ByOrganizationIdOrderByStartedAtDesc(UUID organizationId);
    List<AutomationRun> findTop50ByAutomationRuleIdOrderByStartedAtDesc(UUID automationRuleId);
}
