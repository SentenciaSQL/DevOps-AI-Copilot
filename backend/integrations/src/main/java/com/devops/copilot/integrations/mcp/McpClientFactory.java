package com.devops.copilot.integrations.mcp;

import com.devops.copilot.domain.model.McpServer;
import org.springframework.stereotype.Component;

@Component
public class McpClientFactory {

    private final StreamableHttpMcpClient streamableHttpMcpClient;
    private final StdioMcpClient stdioMcpClient;

    public McpClientFactory(StreamableHttpMcpClient streamableHttpMcpClient, StdioMcpClient stdioMcpClient) {
        this.streamableHttpMcpClient = streamableHttpMcpClient;
        this.stdioMcpClient = stdioMcpClient;
    }

    public McpClient getClient(McpServer.TransportType transportType) {
        return switch (transportType) {
            case STREAMABLE_HTTP -> streamableHttpMcpClient;
            case STDIO -> stdioMcpClient;
        };
    }
}
