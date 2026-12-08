package com.devops.copilot.integrations.mcp;

public record McpToolDescriptor(
        String name,
        String description,
        boolean readOnly,
        String inputSchemaJson) {}
