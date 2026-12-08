package com.devops.copilot.integrations.mcp;

import com.devops.copilot.domain.model.McpServer;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Reference catalogs for known provider integrations.
 *
 * <p>These are NOT live discovered tools. They document expected capabilities
 * until a real MCP server connection succeeds.
 */
@Component
public class ProviderToolCatalog {

    public List<McpToolDescriptor> catalogFor(McpServer.Kind kind) {
        return switch (kind) {
            case GITHUB -> List.of(
                    new McpToolDescriptor("list_pull_requests", "List repository pull requests", true, "{}"),
                    new McpToolDescriptor("get_workflow_run", "Inspect GitHub Actions workflow run", true, "{}"),
                    new McpToolDescriptor("list_repositories", "List accessible repositories", true, "{}"),
                    new McpToolDescriptor("create_issue", "Create a GitHub issue", false, "{}"));
            case JENKINS -> List.of(
                    new McpToolDescriptor("list_jobs", "List Jenkins jobs", true, "{}"),
                    new McpToolDescriptor("get_build", "Fetch build details and status", true, "{}"),
                    new McpToolDescriptor("get_build_logs", "Fetch build console logs", true, "{}"),
                    new McpToolDescriptor("trigger_build", "Trigger a Jenkins job", false, "{}"));
            case KUBERNETES -> List.of(
                    new McpToolDescriptor("list_pods", "List pods in a namespace", true, "{}"),
                    new McpToolDescriptor("describe_pod", "Describe pod status and events", true, "{}"),
                    new McpToolDescriptor("list_deployments", "List deployments", true, "{}"),
                    new McpToolDescriptor("restart_deployment", "Restart a deployment", false, "{}"));
            case CUSTOM -> List.of(
                    new McpToolDescriptor("health_check", "Basic connectivity probe", true, "{}"));
        };
    }
}
