package com.devops.copilot.domain.repository;

import com.devops.copilot.domain.model.AutomationTemplate;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AutomationTemplateRepository extends JpaRepository<AutomationTemplate, UUID> {
    List<AutomationTemplate> findByActiveTrueOrderBySortOrderAsc();
    Optional<AutomationTemplate> findByCodeIgnoreCase(String code);
}
