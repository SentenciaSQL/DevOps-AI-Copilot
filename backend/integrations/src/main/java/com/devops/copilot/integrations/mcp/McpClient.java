package com.devops.copilot.integrations.mcp;

import java.util.Map;

/**
 * Minimal MCP client contract used by the Java backend.
 *
 * <p>Phase 3 implements first-party Streamable HTTP and STDIO clients that speak
 * MCP JSON-RPC. This keeps business authorization in Java while remaining
 * compatible with maintained MCP servers.
 */
public interface McpClient {

    McpConnectionResult testConnection(String endpointOrCommand);

    McpConnectionResult discoverTools(String endpointOrCommand);

    McpToolCallResult callTool(String endpointOrCommand, String toolName, Map<String, Object> arguments);
}
