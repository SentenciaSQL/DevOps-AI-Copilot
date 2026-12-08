package com.devops.copilot.domain.repository;

import com.devops.copilot.domain.model.Project;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectRepository extends JpaRepository<Project, UUID> {
    List<Project> findByOrganizationIdOrderByNameAsc(UUID organizationId);
    long countByOrganizationId(UUID organizationId);
}

