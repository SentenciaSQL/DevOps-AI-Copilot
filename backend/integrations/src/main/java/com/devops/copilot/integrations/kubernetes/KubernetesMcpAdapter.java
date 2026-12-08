package com.devops.copilot.integrations.kubernetes;

import com.devops.copilot.domain.model.McpServer;
import com.devops.copilot.integrations.mcp.McpToolDescriptor;
import com.devops.copilot.integrations.mcp.ProviderToolCatalog;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Kubernetes MCP integration adapter.
 *
 * <p>Defaults to STDIO for local development against a maintained Kubernetes MCP server.
 */
@Component
public class KubernetesMcpAdapter {

    public static final String DEFAULT_NAME = "Kubernetes MCP";
    public static final String DEFAULT_COMMAND = "npx -y kubernetes-mcp-server@latest";

    private final ProviderToolCatalog catalog;

    public KubernetesMcpAdapter(ProviderToolCatalog catalog) {
        this.catalog = catalog;
    }

    public String defaultName() {
        return DEFAULT_NAME;
    }

    public String recommendedEndpoint() {
        return DEFAULT_COMMAND;
    }

    public McpServer.TransportType recommendedTransport() {
        return McpServer.TransportType.STDIO;
    }

    public List<McpToolDescriptor> referenceTools() {
        return catalog.catalogFor(McpServer.Kind.KUBERNETES);
    }
}
