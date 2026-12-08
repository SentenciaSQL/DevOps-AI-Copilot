package com.devops.copilot.integrations.mcp;

import java.util.List;

public record McpConnectionResult(
        boolean success,
        String message,
        String protocolVersion,
        List<McpToolDescriptor> tools) {

    public static McpConnectionResult failed(String message) {
        return new McpConnectionResult(false, message, null, List.of());
    }
}
