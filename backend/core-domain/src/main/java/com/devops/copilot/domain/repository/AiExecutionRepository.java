package com.devops.copilot.domain.repository;

import com.devops.copilot.domain.model.AiExecution;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AiExecutionRepository extends JpaRepository<AiExecution, UUID> {
    List<AiExecution> findTop50ByOrderByStartedAtDesc();
}
