package com.devops.copilot.api.controller;

import com.devops.copilot.api.dto.McpDtos;
import com.devops.copilot.api.service.McpIntegrationService;
import com.devops.copilot.domain.model.McpServer;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/mcp/catalog")
public class McpCatalogController {

    private final McpIntegrationService mcpIntegrationService;

    public McpCatalogController(McpIntegrationService mcpIntegrationService) {
        this.mcpIntegrationService = mcpIntegrationService;
    }

    @GetMapping
    public List<McpDtos.McpToolResponse> referenceCatalog(@RequestParam McpServer.Kind kind) {
        return mcpIntegrationService.referenceCatalog(kind);
    }
}
