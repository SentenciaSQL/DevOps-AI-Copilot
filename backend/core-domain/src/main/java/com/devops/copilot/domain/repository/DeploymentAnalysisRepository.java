package com.devops.copilot.domain.repository;

import com.devops.copilot.domain.model.DeploymentAnalysis;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DeploymentAnalysisRepository extends JpaRepository<DeploymentAnalysis, UUID> {
    List<DeploymentAnalysis> findTop50ByOrderByCreatedAtDesc();
}
