package com.devops.copilot.domain.repository;

import com.devops.copilot.domain.model.McpExecution;
import java.util.List;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface McpExecutionRepository extends JpaRepository<McpExecution, UUID> {
    List<McpExecution> findTop50ByOrderByStartedAtDesc();

    List<McpExecution> findTop50ByMcpServerIdOrderByStartedAtDesc(UUID mcpServerId);
}
