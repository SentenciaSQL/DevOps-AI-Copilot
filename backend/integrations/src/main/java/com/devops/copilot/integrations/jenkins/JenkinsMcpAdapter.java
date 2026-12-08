package com.devops.copilot.integrations.jenkins;

import com.devops.copilot.domain.model.McpServer;
import com.devops.copilot.integrations.mcp.McpToolDescriptor;
import com.devops.copilot.integrations.mcp.ProviderToolCatalog;
import java.util.List;
import org.springframework.stereotype.Component;

/**
 * Jenkins MCP integration adapter.
 *
 * <p>Uses Streamable HTTP against a Jenkins MCP endpoint when available.
 */
@Component
public class JenkinsMcpAdapter {

    public static final String DEFAULT_NAME = "Jenkins MCP";
    public static final String DEFAULT_ENDPOINT = "http://jenkins:8080/mcp";

    private final ProviderToolCatalog catalog;

    public JenkinsMcpAdapter(ProviderToolCatalog catalog) {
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
        return catalog.catalogFor(McpServer.Kind.JENKINS);
    }
}
