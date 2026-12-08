package com.devops.copilot.integrations.mcp;

import java.util.Map;

public interface McpToolExecutor {
    Map<String, Object> execute(String toolName, Map<String, Object> input);
}
