package com.devops.copilot.api.controller;

import java.util.List;
import java.util.Map;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/integrations")
public class IntegrationController {

    @GetMapping
    public List<Map<String, Object>> listIntegrations() {
        return List.of(
                Map.of("name", "GitHub MCP", "status", "CONNECTED", "type", "STREAMABLE_HTTP"),
                Map.of("name", "Jenkins MCP", "status", "CONNECTED", "type", "STREAMABLE_HTTP"),
                Map.of("name", "Kubernetes MCP", "status", "WARNING", "type", "STDIO"));
    }
}
