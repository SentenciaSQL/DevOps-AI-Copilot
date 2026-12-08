package com.devops.copilot.api.controller;

import com.devops.copilot.api.dto.McpDtos;
import com.devops.copilot.api.service.McpIntegrationService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Compatibility endpoint used by the overview/integrations UI.
 * Backed by persisted MCP server registrations (Phase 3).
 */
@RestController
@RequestMapping("/api/v1/integrations")
public class IntegrationController {

    private final McpIntegrationService mcpIntegrationService;

    public IntegrationController(McpIntegrationService mcpIntegrationService) {
        this.mcpIntegrationService = mcpIntegrationService;
    }

    @GetMapping
    public List<McpDtos.McpServerResponse> listIntegrations() {
        return mcpIntegrationService.listServers();
    }
}
