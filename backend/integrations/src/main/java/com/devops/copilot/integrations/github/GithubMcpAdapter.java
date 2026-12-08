package com.devops.copilot.integrations.github;

import com.devops.copilot.integrations.mcp.McpToolDescriptor;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class GithubMcpAdapter {

    public List<McpToolDescriptor> discoverTools() {
        return List.of(
                new McpToolDescriptor("list_pull_requests", "List repository pull requests", true),
                new McpToolDescriptor("get_workflow_run", "Inspect workflow execution details", true));
    }
}
