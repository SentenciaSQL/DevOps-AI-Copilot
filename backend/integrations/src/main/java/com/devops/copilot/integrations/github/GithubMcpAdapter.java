package com.devops.copilot.integrations.github;

import com.devops.copilot.domain.model.McpServer;
import com.devops.copilot.integrations.mcp.McpToolDescriptor;
import com.devops.copilot.integrations.mcp.ProviderToolCatalog;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * GitHub MCP integration adapter.
 *
 * <p>Prefers a maintained remote GitHub MCP server over Streamable HTTP.
 * Live tool discovery happens only after a successful MCP connection.
 */
@Component
public class GithubMcpAdapter {

    public static final String DEFAULT_NAME = "GitHub MCP";
    public static final String DEFAULT_ENDPOINT = "https://api.githubcopilot.com/mcp/";

    private final ProviderToolCatalog catalog;

    public GithubMcpAdapter(ProviderToolCatalog catalog) {
        this.catalog = catalog;
    }

    public String defaultName() {
        return DEFAULT_NAME;
    }

    public String recommendedEndpoint() {
        return DEFAULT_ENDPOINT;
    }

    public McpServer.TransportType recommendedTransport() {
        return McpServer.TransportType.STREAMABLE_HTTP;
    }

    public List<McpToolDescriptor> referenceTools() {
        return catalog.catalogFor(McpServer.Kind.GITHUB);
    }
}
