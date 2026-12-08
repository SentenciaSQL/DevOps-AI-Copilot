package com.devops.copilot.domain.repository;

import com.devops.copilot.domain.model.AuditLog;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AuditLogRepository extends JpaRepository<AuditLog, UUID> {
    List<AuditLog> findTop100ByOrderByCreatedAtDesc();
    List<AuditLog> findTop50ByOrganizationIdOrderByCreatedAtDesc(UUID organizationId);
}
