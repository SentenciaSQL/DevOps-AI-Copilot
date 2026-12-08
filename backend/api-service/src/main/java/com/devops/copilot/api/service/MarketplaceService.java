package com.devops.copilot.api.service;

import com.devops.copilot.api.dto.LaunchDtos;
import com.devops.copilot.api.dto.McpDtos;
import com.devops.copilot.domain.model.McpServer;
import com.devops.copilot.domain.model.McpTool;
import com.devops.copilot.domain.repository.McpServerRepository;
import com.devops.copilot.domain.repository.McpToolRepository;
import com.devops.copilot.integrations.mcp.McpToolDescriptor;
import com.devops.copilot.integrations.mcp.ProviderToolCatalog;
import com.devops.copilot.security.UserPrincipal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class MarketplaceService {

    private final McpServerRepository serverRepository;
    private final McpToolRepository toolRepository;
    private final ProviderToolCatalog catalog;
    private final AuthorizationService authorizationService;

    public MarketplaceService(
            McpServerRepository serverRepository,
            McpToolRepository toolRepository,
            ProviderToolCatalog catalog,
            AuthorizationService authorizationService) {
        this.serverRepository = serverRepository;
        this.toolRepository = toolRepository;
        this.catalog = catalog;
        this.authorizationService = authorizationService;
    }

    @Transactional(readOnly = true)
    public List<LaunchDtos.MarketplaceItem> catalog() {
        UserPrincipal user = authorizationService.requireUser();
        List<LaunchDtos.MarketplaceItem> items = new ArrayList<>();
        items.add(itemFor(user, McpServer.Kind.GITHUB, "GitHub",
                "Source control, pull requests, Actions runs, and issues via MCP.",
                List.of("list PRs", "workflow runs", "repositories", "create issues"),
                "Create an MCP server with kind=GITHUB and a Streamable HTTP endpoint. Provide a PAT via credentialsSecret. Prefer allowlisted read-only tools first."));
        items.add(itemFor(user, McpServer.Kind.JENKINS, "Jenkins",
                "CI jobs, build status, console logs, and gated build triggers.",
                List.of("list jobs", "build details", "console logs", "trigger build (approval)"),
                "Register kind=JENKINS with your Jenkins MCP HTTP endpoint. Mutating tools always require OperationApproval."));
        items.add(itemFor(user, McpServer.Kind.KUBERNETES, "Kubernetes",
                "Cluster inventory, pod health, deployments, and restart recommendations.",
                List.of("list pods", "describe pod", "list deployments", "restart deployment (approval)"),
                "Register kind=KUBERNETES. STREAMABLE_HTTP is required for multi-replica backends; STDIO is local-dev only."));
        items.add(itemFor(user, McpServer.Kind.CUSTOM, "Custom MCP",
                "Bring any MCP-compatible DevOps tool with an explicit allowlist.",
                List.of("health_check", "custom tools after discovery"),
                "Use kind=CUSTOM, set endpointOrCommand, then Test Connection → Discover Tools → Allowlist."));
        return items;
    }

    private LaunchDtos.MarketplaceItem itemFor(
            UserPrincipal user,
            McpServer.Kind kind,
            String name,
            String description,
            List<String> capabilities,
            String instructions) {
        Optional<McpServer> connected = serverRepository.findAll().stream()
                .filter(server -> server.getKind() == kind)
                .filter(server -> user.getOrganizationId() == null
                        || user.getOrganizationId().equals(server.getOrganizationId())
                        || server.getOrganizationId() == null)
                .findFirst();

        List<McpDtos.McpToolResponse> tools;
        String dataMode;
        String status;
        UUID id = null;
        if (connected.isPresent()) {
            McpServer server = connected.get();
            id = server.getId();
            status = server.getStatus().name();
            List<McpTool> discovered = toolRepository.findByMcpServerIdOrderByToolNameAsc(server.getId());
            if (!discovered.isEmpty()) {
                dataMode = "LIVE_DISCOVERED";
                tools = discovered.stream()
                        .map(t -> new McpDtos.McpToolResponse(
                                t.getId(), t.getToolName(), t.getDescription(), t.isReadOnly(), "LIVE_DISCOVERED"))
                        .toList();
            } else {
                dataMode = "REFERENCE_CATALOG";
                tools = referenceTools(kind);
            }
        } else {
            status = "NOT_CONNECTED";
            dataMode = "REFERENCE_CATALOG";
            tools = referenceTools(kind);
        }
        return new LaunchDtos.MarketplaceItem(
                kind.name(), name, description, capabilities, status, instructions, tools, id, dataMode);
    }

    private List<McpDtos.McpToolResponse> referenceTools(McpServer.Kind kind) {
        return catalog.catalogFor(kind).stream()
                .map(this::toTool)
                .toList();
    }

    private McpDtos.McpToolResponse toTool(McpToolDescriptor d) {
        return new McpDtos.McpToolResponse(null, d.name(), d.description(), d.readOnly(), "REFERENCE_CATALOG");
    }
}
