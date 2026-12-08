package com.devops.copilot.domain.repository;

import com.devops.copilot.domain.model.SubscriptionPlan;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SubscriptionPlanRepository extends JpaRepository<SubscriptionPlan, UUID> {
    Optional<SubscriptionPlan> findByCodeIgnoreCase(String code);
    List<SubscriptionPlan> findByActiveTrueOrderBySortOrderAsc();
}
