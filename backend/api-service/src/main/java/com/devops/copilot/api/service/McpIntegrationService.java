package com.devops.copilot.api.service;

import com.devops.copilot.api.dto.McpDtos;
import com.devops.copilot.domain.model.McpExecution;
import com.devops.copilot.domain.model.McpServer;
import com.devops.copilot.domain.model.McpTool;
import com.devops.copilot.domain.repository.McpExecutionRepository;
import com.devops.copilot.domain.repository.McpServerRepository;
import com.devops.copilot.domain.repository.McpToolRepository;
import com.devops.copilot.integrations.mcp.McpClient;
import com.devops.copilot.integrations.mcp.McpClientFactory;
import com.devops.copilot.integrations.mcp.McpConnectionResult;
import com.devops.copilot.integrations.mcp.McpToolCallResult;
import com.devops.copilot.integrations.mcp.McpToolDescriptor;
import com.devops.copilot.integrations.mcp.ProviderToolCatalog;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class McpIntegrationService {

    private final McpServerRepository serverRepository;
    private final McpToolRepository toolRepository;
    private final McpExecutionRepository executionRepository;
    private final McpClientFactory clientFactory;
    private final ProviderToolCatalog providerToolCatalog;
    private final ObjectMapper objectMapper;
    private final SecretEncryptionService secretEncryptionService;
    private final AuditService auditService;
    private final AuthorizationService authorizationService;
    private final PlanLimitService planLimitService;

    public McpIntegrationService(
            McpServerRepository serverRepository,
            McpToolRepository toolRepository,
            McpExecutionRepository executionRepository,
            McpClientFactory clientFactory,
            ProviderToolCatalog providerToolCatalog,
            ObjectMapper objectMapper,
            SecretEncryptionService secretEncryptionService,
            AuditService auditService,
            AuthorizationService authorizationService,
            PlanLimitService planLimitService) {
        this.serverRepository = serverRepository;
        this.toolRepository = toolRepository;
        this.executionRepository = executionRepository;
        this.clientFactory = clientFactory;
        this.providerToolCatalog = providerToolCatalog;
        this.objectMapper = objectMapper;
        this.secretEncryptionService = secretEncryptionService;
        this.auditService = auditService;
        this.authorizationService = authorizationService;
        this.planLimitService = planLimitService;
    }

    @Transactional(readOnly = true)
    public List<McpDtos.McpServerResponse> listServers() {
        var user = authorizationService.requireUser();
        return serverRepository.findAllByOrderByCreatedAtAsc().stream()
                .filter(server -> user.getOrganizationId() == null
                        || user.getOrganizationId().equals(server.getOrganizationId())
                        || server.getOrganizationId() == null)
                .map(this::toServerResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public McpDtos.McpServerResponse getServer(UUID id) {
        return toServerResponse(requireOrgServer(id));
    }

    @Transactional
    public McpDtos.McpServerResponse createServer(McpDtos.CreateMcpServerRequest request) {
        authorizationService.requireRole(
                com.devops.copilot.domain.model.AppUser.GlobalRole.OWNER,
                com.devops.copilot.domain.model.AppUser.GlobalRole.ADMIN,
                com.devops.copilot.domain.model.AppUser.GlobalRole.OPERATOR);
        planLimitService.assertCanAddMcp(authorizationService.requireUser().getOrganizationId());
        validateEndpoint(request.transportType(), request.endpointOrCommand());
        McpServer server = new McpServer();
        server.setName(request.name().trim());
        server.setKind(request.kind());
        server.setTransportType(request.transportType());
        server.setEndpointOrCommand(request.endpointOrCommand().trim());
        server.setEnabled(request.enabled() == null || request.enabled());
        server.setAllowlisted(request.allowlisted() == null || request.allowlisted());
        server.setReadOnlyDefault(request.readOnlyDefault() == null || request.readOnlyDefault());
        server.setMaxExecutionsPerMinute(
                request.maxExecutionsPerMinute() == null ? 30 : request.maxExecutionsPerMinute());
        if (request.credentialsSecret() != null && !request.credentialsSecret().isBlank()) {
            server.setCredentialsEncrypted(secretEncryptionService.encrypt(request.credentialsSecret().trim()));
        }
        server.setOrganizationId(authorizationService.requireUser().getOrganizationId());
        server.setStatus(McpServer.ConnectionStatus.DISCONNECTED);
        server.setUpdatedAt(OffsetDateTime.now());
        McpServer saved = serverRepository.save(server);
        auditService.record("MCP_SERVER_CREATED", "MCP_SERVER", saved.getId().toString(), Map.of("name", saved.getName()));
        return toServerResponse(saved);
    }

    @Transactional
    public McpDtos.McpServerResponse updateServer(UUID id, McpDtos.UpdateMcpServerRequest request) {
        authorizationService.requireRole(
                com.devops.copilot.domain.model.AppUser.GlobalRole.OWNER,
                com.devops.copilot.domain.model.AppUser.GlobalRole.ADMIN,
                com.devops.copilot.domain.model.AppUser.GlobalRole.OPERATOR);
        McpServer server = requireServer(id);
        if (request.name() != null && !request.name().isBlank()) {
            server.setName(request.name().trim());
        }
        if (request.transportType() != null) {
            server.setTransportType(request.transportType());
        }
        if (request.endpointOrCommand() != null && !request.endpointOrCommand().isBlank()) {
            validateEndpoint(
                    request.transportType() == null ? server.getTransportType() : request.transportType(),
                    request.endpointOrCommand());
            server.setEndpointOrCommand(request.endpointOrCommand().trim());
        }
        if (request.enabled() != null) {
            server.setEnabled(request.enabled());
        }
        if (request.allowlisted() != null) {
            server.setAllowlisted(request.allowlisted());
        }
        if (request.readOnlyDefault() != null) {
            server.setReadOnlyDefault(request.readOnlyDefault());
        }
        if (request.maxExecutionsPerMinute() != null) {
            server.setMaxExecutionsPerMinute(request.maxExecutionsPerMinute());
        }
        if (request.credentialsSecret() != null && !request.credentialsSecret().isBlank()) {
            server.setCredentialsEncrypted(secretEncryptionService.encrypt(request.credentialsSecret().trim()));
        }
        server.setUpdatedAt(OffsetDateTime.now());
        McpServer saved = serverRepository.save(server);
        auditService.record("MCP_SERVER_UPDATED", "MCP_SERVER", saved.getId().toString(), Map.of());
        return toServerResponse(saved);
    }

    @Transactional
    public void deleteServer(UUID id) {
        McpServer server = requireServer(id);
        toolRepository.deleteByMcpServerId(server.getId());
        serverRepository.delete(server);
    }

    @Transactional
    public McpDtos.ConnectionTestResponse testConnection(UUID id) {
        McpServer server = requireServer(id);
        ensureAllowlistedAndEnabled(server);

        McpClient client = clientFactory.getClient(server.getTransportType());
        McpConnectionResult result = client.testConnection(server.getEndpointOrCommand());
        server.setLastCheckedAt(OffsetDateTime.now());
        server.setUpdatedAt(OffsetDateTime.now());

        if (result.success()) {
            server.setStatus(McpServer.ConnectionStatus.CONNECTED);
            server.setLastError(null);
        } else {
            server.setStatus(McpServer.ConnectionStatus.ERROR);
            server.setLastError(result.message());
        }
        serverRepository.save(server);

        return new McpDtos.ConnectionTestResponse(
                server.getId(),
                result.success(),
                result.message(),
                result.protocolVersion(),
                server.getStatus().name());
    }

    @Transactional
    public McpDtos.DiscoverToolsResponse discoverTools(UUID id) {
        McpServer server = requireServer(id);
        ensureAllowlistedAndEnabled(server);

        McpClient client = clientFactory.getClient(server.getTransportType());
        McpConnectionResult result = client.discoverTools(server.getEndpointOrCommand());
        server.setLastCheckedAt(OffsetDateTime.now());
        server.setUpdatedAt(OffsetDateTime.now());

        if (!result.success()) {
            server.setStatus(McpServer.ConnectionStatus.ERROR);
            server.setLastError(result.message());
            serverRepository.save(server);
            return new McpDtos.DiscoverToolsResponse(server.getId(), false, result.message(), List.of());
        }

        toolRepository.deleteByMcpServerId(server.getId());
        List<McpTool> saved = result.tools().stream()
                .map(descriptor -> toToolEntity(server.getId(), descriptor))
                .map(toolRepository::save)
                .toList();

        server.setStatus(McpServer.ConnectionStatus.CONNECTED);
        server.setLastError(null);
        serverRepository.save(server);

        List<McpDtos.McpToolResponse> tools = saved.stream()
                .map(tool -> new McpDtos.McpToolResponse(
                        tool.getId(),
                        tool.getToolName(),
                        tool.getDescription(),
                        tool.isReadOnly(),
                        "LIVE_DISCOVERED"))
                .toList();

        return new McpDtos.DiscoverToolsResponse(server.getId(), true, result.message(), tools);
    }

    @Transactional
    public McpDtos.ExecuteToolResponse executeTool(UUID serverId, String toolName, McpDtos.ExecuteToolRequest request) {
        authorizationService.requireUser();
        McpServer server = requireServer(serverId);
        ensureAllowlistedAndEnabled(server);
        validateToolName(toolName);

        McpTool tool = toolRepository
                .findByMcpServerIdAndToolName(serverId, toolName)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Tool not found for server. Run discover tools first: " + toolName));

        boolean approveMutating = request != null && Boolean.TRUE.equals(request.approveMutating());
        if (!tool.isReadOnly() && !approveMutating) {
            McpExecution denied = persistExecution(
                    serverId,
                    tool,
                    request == null ? Map.of() : request.arguments(),
                    McpExecution.Status.DENIED,
                    null,
                    "Mutating MCP tool requires explicit approval",
                    0);
            auditService.record("MCP_TOOL_DENIED", "MCP_TOOL", toolName, Map.of("serverId", serverId.toString()));
            return toExecuteResponse(denied);
        }

        Map<String, Object> arguments = request == null || request.arguments() == null
                ? Map.of()
                : request.arguments();
        validateArguments(arguments);

        McpClient client = clientFactory.getClient(server.getTransportType());
        McpToolCallResult result = client.callTool(server.getEndpointOrCommand(), toolName, arguments);

        McpExecution.Status status = result.success() ? McpExecution.Status.SUCCESS : McpExecution.Status.FAILED;
        McpExecution execution = persistExecution(
                serverId,
                tool,
                arguments,
                status,
                result.responseJson(),
                result.errorMessage(),
                result.durationMs());

        server.setLastCheckedAt(OffsetDateTime.now());
        if (!result.success()) {
            server.setStatus(McpServer.ConnectionStatus.WARNING);
            server.setLastError(result.errorMessage());
        }
        serverRepository.save(server);
        auditService.record(
                "MCP_TOOL_EXECUTED",
                "MCP_EXECUTION",
                execution.getId().toString(),
                Map.of("tool", toolName, "status", status.name(), "readOnly", tool.isReadOnly()));

        return toExecuteResponse(execution);
    }

    @Transactional(readOnly = true)
    public List<McpDtos.McpExecutionResponse> listExecutions(UUID serverId) {
        List<McpExecution> executions = serverId == null
                ? executionRepository.findTop50ByOrderByStartedAtDesc()
                : executionRepository.findTop50ByMcpServerIdOrderByStartedAtDesc(serverId);
        return executions.stream().map(McpDtos::fromExecution).toList();
    }

    @Transactional(readOnly = true)
    public List<McpDtos.McpToolResponse> referenceCatalog(McpServer.Kind kind) {
        return providerToolCatalog.catalogFor(kind).stream()
                .map(tool -> new McpDtos.McpToolResponse(
                        null, tool.name(), tool.description(), tool.readOnly(), "REFERENCE_CATALOG"))
                .toList();
    }

    private McpServer requireServer(UUID id) {
        return requireOrgServer(id);
    }

    private McpServer requireOrgServer(UUID id) {
        McpServer server = serverRepository
                .findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "MCP server not found"));
        var user = authorizationService.requireUser();
        if (server.getOrganizationId() != null
                && user.getOrganizationId() != null
                && !user.getOrganizationId().equals(server.getOrganizationId())
                && !"OWNER".equals(user.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "MCP server belongs to another organization");
        }
        return server;
    }

    private void ensureAllowlistedAndEnabled(McpServer server) {
        if (!server.isAllowlisted()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "MCP server is not allowlisted");
        }
        if (!server.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "MCP server is disabled");
        }
    }

    private void validateEndpoint(McpServer.TransportType transportType, String endpointOrCommand) {
        if (endpointOrCommand == null || endpointOrCommand.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "endpointOrCommand is required");
        }
        String value = endpointOrCommand.trim().toLowerCase();
        if (transportType == McpServer.TransportType.STDIO) {
            if (value.contains("&&") || value.contains(";") || value.contains("`") || value.contains("|")
                    || value.contains("$(") || value.contains(" rm ") || value.contains("curl ")
                    || value.contains("wget ")) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "STDIO MCP command rejected: shell metacharacters / dangerous tokens are not allowed");
            }
        }
    }

    private void validateToolName(String toolName) {
        if (toolName == null || !toolName.matches("[A-Za-z0-9_./:-]{1,128}")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid tool name");
        }
        String lower = toolName.toLowerCase();
        if (lower.contains("shell") || lower.contains("exec") || lower.contains("bash") || lower.contains("cmd")) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN, "Arbitrary shell/exec MCP tools are blocked by policy");
        }
    }

    private void validateArguments(Map<String, Object> arguments) {
        if (arguments == null) {
            return;
        }
        for (Map.Entry<String, Object> entry : arguments.entrySet()) {
            String key = String.valueOf(entry.getKey()).toLowerCase();
            String value = String.valueOf(entry.getValue()).toLowerCase();
            if (key.contains("command") || key.contains("script") || key.contains("shell")) {
                throw new ResponseStatusException(
                        HttpStatus.FORBIDDEN, "Argument '" + entry.getKey() + "' is blocked by execution policy");
            }
            if (value.contains("rm -rf") || value.contains("/etc/passwd") || value.contains("`")) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Argument value rejected by execution policy");
            }
        }
    }

    private McpTool toToolEntity(UUID serverId, McpToolDescriptor descriptor) {
        McpTool tool = new McpTool();
        tool.setMcpServerId(serverId);
        tool.setToolName(descriptor.name());
        tool.setDescription(descriptor.description());
        tool.setReadOnly(descriptor.readOnly());
        tool.setInputSchemaJson(descriptor.inputSchemaJson());
        tool.setDiscoveredAt(OffsetDateTime.now());
        return tool;
    }

    private McpExecution persistExecution(
            UUID serverId,
            McpTool tool,
            Map<String, Object> arguments,
            McpExecution.Status status,
            String responseJson,
            String errorMessage,
            long durationMs) {
        McpExecution execution = new McpExecution();
        execution.setMcpServerId(serverId);
        execution.setToolName(tool.getToolName());
        execution.setReadOnly(tool.isReadOnly());
        execution.setStatus(status);
        execution.setDurationMs(durationMs);
        execution.setResponseJson(responseJson);
        execution.setErrorMessage(errorMessage);
        execution.setFinishedAt(OffsetDateTime.now());
        try {
            execution.setRequestJson(objectMapper.writeValueAsString(arguments));
        } catch (Exception ex) {
            execution.setRequestJson("{\"error\":\"failed to serialize arguments\"}");
        }
        return executionRepository.save(execution);
    }

    private McpDtos.ExecuteToolResponse toExecuteResponse(McpExecution execution) {
        return new McpDtos.ExecuteToolResponse(
                execution.getId(),
                execution.getMcpServerId(),
                execution.getToolName(),
                execution.getStatus().name(),
                execution.isReadOnly(),
                execution.getDurationMs(),
                execution.getResponseJson(),
                execution.getErrorMessage());
    }

    private McpDtos.McpServerResponse toServerResponse(McpServer server) {
        List<McpTool> liveTools = toolRepository.findByMcpServerIdOrderByToolNameAsc(server.getId());
        List<McpDtos.McpToolResponse> tools;
        String dataMode;

        if (!liveTools.isEmpty()) {
            dataMode = "LIVE_DISCOVERED";
            tools = liveTools.stream()
                    .map(tool -> new McpDtos.McpToolResponse(
                            tool.getId(),
                            tool.getToolName(),
                            tool.getDescription(),
                            tool.isReadOnly(),
                            "LIVE_DISCOVERED"))
                    .toList();
        } else {
            dataMode = "REFERENCE_CATALOG";
            tools = providerToolCatalog.catalogFor(server.getKind()).stream()
                    .map(tool -> new McpDtos.McpToolResponse(
                            null, tool.name(), tool.description(), tool.readOnly(), "REFERENCE_CATALOG"))
                    .toList();
        }

        return new McpDtos.McpServerResponse(
                server.getId(),
                server.getName(),
                server.getKind().name(),
                server.getTransportType().name(),
                server.getEndpointOrCommand(),
                server.isEnabled(),
                server.isAllowlisted(),
                server.isReadOnlyDefault(),
                server.getCredentialsEncrypted() != null && !server.getCredentialsEncrypted().isBlank(),
                server.getMaxExecutionsPerMinute(),
                server.getStatus().name().toLowerCase(),
                server.getLastError(),
                server.getLastCheckedAt(),
                tools,
                dataMode);
    }
}
