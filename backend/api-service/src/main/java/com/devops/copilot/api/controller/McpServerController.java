package com.devops.copilot.api.controller;

import com.devops.copilot.api.dto.McpDtos;
import com.devops.copilot.api.service.McpIntegrationService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/mcp/servers")
public class McpServerController {

    private final McpIntegrationService mcpIntegrationService;

    public McpServerController(McpIntegrationService mcpIntegrationService) {
        this.mcpIntegrationService = mcpIntegrationService;
    }

    @GetMapping
    public List<McpDtos.McpServerResponse> listServers() {
        return mcpIntegrationService.listServers();
    }

    @GetMapping("/{id}")
    public McpDtos.McpServerResponse getServer(@PathVariable UUID id) {
        return mcpIntegrationService.getServer(id);
    }

    @PostMapping
    public McpDtos.McpServerResponse createServer(@Valid @RequestBody McpDtos.CreateMcpServerRequest request) {
        return mcpIntegrationService.createServer(request);
    }

    @PutMapping("/{id}")
    public McpDtos.McpServerResponse updateServer(
            @PathVariable UUID id, @RequestBody McpDtos.UpdateMcpServerRequest request) {
        return mcpIntegrationService.updateServer(id, request);
    }

    @DeleteMapping("/{id}")
    public void deleteServer(@PathVariable UUID id) {
        mcpIntegrationService.deleteServer(id);
    }

    @PostMapping("/{id}/test")
    public McpDtos.ConnectionTestResponse testConnection(@PathVariable UUID id) {
        return mcpIntegrationService.testConnection(id);
    }

    @PostMapping("/{id}/discover")
    public McpDtos.DiscoverToolsResponse discoverTools(@PathVariable UUID id) {
        return mcpIntegrationService.discoverTools(id);
    }

    @PostMapping("/{id}/tools/{toolName}/execute")
    public McpDtos.ExecuteToolResponse executeTool(
            @PathVariable UUID id,
            @PathVariable String toolName,
            @RequestBody(required = false) McpDtos.ExecuteToolRequest request) {
        return mcpIntegrationService.executeTool(id, toolName, request);
    }
}
