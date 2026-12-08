package com.devops.copilot.domain.repository;

import com.devops.copilot.domain.model.ProjectMembership;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProjectMembershipRepository extends JpaRepository<ProjectMembership, UUID> {
    Optional<ProjectMembership> findByProjectIdAndUserId(UUID projectId, UUID userId);
    List<ProjectMembership> findByUserId(UUID userId);
}
