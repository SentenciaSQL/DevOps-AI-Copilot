package com.devops.copilot.domain.repository;

import com.devops.copilot.domain.model.ProductAnalyticsEvent;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductAnalyticsEventRepository extends JpaRepository<ProductAnalyticsEvent, UUID> {
    List<ProductAnalyticsEvent> findTop100ByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);

    long countByOrganizationIdAndCreatedAtAfter(UUID organizationId, OffsetDateTime after);

    long countByOrganizationIdAndCategoryAndCreatedAtAfter(UUID organizationId, String category, OffsetDateTime after);

    @Query("select e.eventName, count(e) from ProductAnalyticsEvent e where e.organizationId = :orgId and e.createdAt >= :after group by e.eventName order by count(e) desc")
    List<Object[]> topEvents(@Param("orgId") UUID orgId, @Param("after") OffsetDateTime after);
}
