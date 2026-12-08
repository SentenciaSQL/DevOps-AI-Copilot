package com.devops.copilot.api.controller;

import com.devops.copilot.api.dto.McpDtos;
import com.devops.copilot.api.service.McpIntegrationService;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/mcp/executions")
public class McpExecutionController {

    private final McpIntegrationService mcpIntegrationService;

    public McpExecutionController(McpIntegrationService mcpIntegrationService) {
        this.mcpIntegrationService = mcpIntegrationService;
    }

    @GetMapping
    public List<McpDtos.McpExecutionResponse> listExecutions(
            @RequestParam(required = false) UUID serverId) {
        return mcpIntegrationService.listExecutions(serverId);
    }
}
