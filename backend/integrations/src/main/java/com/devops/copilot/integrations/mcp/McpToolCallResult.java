package com.devops.copilot.integrations.mcp;

public record McpToolCallResult(
        boolean success,
        String toolName,
        String responseJson,
        String errorMessage,
        long durationMs) {

    public static McpToolCallResult failed(String toolName, String error, long durationMs) {
        return new McpToolCallResult(false, toolName, null, error, durationMs);
    }
}
