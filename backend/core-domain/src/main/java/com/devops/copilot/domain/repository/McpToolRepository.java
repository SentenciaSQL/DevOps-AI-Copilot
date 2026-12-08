package com.devops.copilot.domain.repository;

import com.devops.copilot.domain.model.McpTool;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.jpa.repository.JpaRepository;

public interface McpToolRepository extends JpaRepository<McpTool, UUID> {
    List<McpTool> findByMcpServerIdOrderByToolNameAsc(UUID mcpServerId);

    Optional<McpTool> findByMcpServerIdAndToolName(UUID mcpServerId, String toolName);

    void deleteByMcpServerId(UUID mcpServerId);
}
