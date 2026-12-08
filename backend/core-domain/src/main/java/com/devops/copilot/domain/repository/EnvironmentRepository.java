package com.devops.copilot.domain.repository;

import com.devops.copilot.domain.model.EnvironmentEntity;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface EnvironmentRepository extends JpaRepository<EnvironmentEntity, UUID> {
    List<EnvironmentEntity> findByProjectIdOrderByNameAsc(UUID projectId);
}
