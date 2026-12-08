package com.devops.copilot.api.config;

import com.devops.copilot.domain.model.McpServer;
import com.devops.copilot.domain.repository.McpServerRepository;
import com.devops.copilot.integrations.github.GithubMcpAdapter;
import com.devops.copilot.integrations.jenkins.JenkinsMcpAdapter;
import com.devops.copilot.integrations.kubernetes.KubernetesMcpAdapter;
import java.time.OffsetDateTime;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * Seeds default GitHub, Jenkins, and Kubernetes MCP server registrations.
 *
 * <p>Seeded servers start disconnected. A successful test/discover against a real
 * MCP endpoint is required before tools are treated as live.
 */
@Component
public class McpDataSeeder implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(McpDataSeeder.class);

    private final McpServerRepository serverRepository;
    private final GithubMcpAdapter githubMcpAdapter;
    private final JenkinsMcpAdapter jenkinsMcpAdapter;
    private final KubernetesMcpAdapter kubernetesMcpAdapter;

    public McpDataSeeder(
            McpServerRepository serverRepository,
            GithubMcpAdapter githubMcpAdapter,
            JenkinsMcpAdapter jenkinsMcpAdapter,
            KubernetesMcpAdapter kubernetesMcpAdapter) {
        this.serverRepository = serverRepository;
        this.githubMcpAdapter = githubMcpAdapter;
        this.jenkinsMcpAdapter = jenkinsMcpAdapter;
        this.kubernetesMcpAdapter = kubernetesMcpAdapter;
    }

    @Override
    public void run(ApplicationArguments args) {
        seedIfMissing(
                githubMcpAdapter.defaultName(),
                McpServer.Kind.GITHUB,
                githubMcpAdapter.recommendedTransport(),
                githubMcpAdapter.recommendedEndpoint());
        seedIfMissing(
                jenkinsMcpAdapter.defaultName(),
                McpServer.Kind.JENKINS,
                jenkinsMcpAdapter.recommendedTransport(),
                jenkinsMcpAdapter.recommendedEndpoint());
        seedIfMissing(
                kubernetesMcpAdapter.defaultName(),
                McpServer.Kind.KUBERNETES,
                kubernetesMcpAdapter.recommendedTransport(),
                kubernetesMcpAdapter.recommendedEndpoint());
    }

    private void seedIfMissing(
            String name, McpServer.Kind kind, McpServer.TransportType transport, String endpoint) {
        if (serverRepository.findByNameIgnoreCase(name).isPresent()) {
            return;
        }

        McpServer server = new McpServer();
        server.setName(name);
        server.setKind(kind);
        server.setTransportType(transport);
        server.setEndpointOrCommand(endpoint);
        server.setEnabled(true);
        server.setAllowlisted(true);
        server.setStatus(McpServer.ConnectionStatus.DISCONNECTED);
        server.setCreatedAt(OffsetDateTime.now());
        server.setUpdatedAt(OffsetDateTime.now());
        serverRepository.save(server);
        log.info("Seeded MCP server registration '{}' ({})", name, transport);
    }
}
