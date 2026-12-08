package com.devops.copilot.domain.repository;

import com.devops.copilot.domain.model.McpServer;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface McpServerRepository extends JpaRepository<McpServer, UUID> {
    List<McpServer> findAllByOrderByCreatedAtAsc();

    Optional<McpServer> findByNameIgnoreCase(String name);

    long countByOrganizationId(UUID organizationId);
}
