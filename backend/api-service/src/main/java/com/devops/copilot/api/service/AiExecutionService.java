package com.devops.copilot.api.service;

import com.devops.copilot.api.dto.AiDtos;
import com.devops.copilot.domain.model.AiExecution;
import com.devops.copilot.domain.model.AiExecutionEvent;
import com.devops.copilot.domain.model.OperationApproval;
import com.devops.copilot.domain.repository.AiExecutionEventRepository;
import com.devops.copilot.domain.repository.AiExecutionRepository;
import com.devops.copilot.domain.repository.McpToolRepository;
import com.devops.copilot.domain.repository.OperationApprovalRepository;
import com.devops.copilot.security.UserPrincipal;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AiExecutionService {

    private static final Logger log = LoggerFactory.getLogger(AiExecutionService.class);

    private final AiExecutionRepository executionRepository;
    private final AiExecutionEventRepository eventRepository;
    private final OperationApprovalRepository approvalRepository;
    private final McpToolRepository toolRepository;
    private final AiAgentClient aiAgentClient;
    private final ObjectMapper objectMapper;
    private final AuthorizationService authorizationService;
    private final AuditService auditService;
    private final PlanLimitService planLimitService;
    private final AiJobQueueService aiJobQueueService;
    private final ExecutorService executorService = Executors.newCachedThreadPool();

    public AiExecutionService(
            AiExecutionRepository executionRepository,
            AiExecutionEventRepository eventRepository,
            OperationApprovalRepository approvalRepository,
            McpToolRepository toolRepository,
            AiAgentClient aiAgentClient,
            ObjectMapper objectMapper,
            AuthorizationService authorizationService,
            AuditService auditService,
            PlanLimitService planLimitService,
            AiJobQueueService aiJobQueueService) {
        this.executionRepository = executionRepository;
        this.eventRepository = eventRepository;
        this.approvalRepository = approvalRepository;
        this.toolRepository = toolRepository;
        this.aiAgentClient = aiAgentClient;
        this.objectMapper = objectMapper;
        this.authorizationService = authorizationService;
        this.auditService = auditService;
        this.planLimitService = planLimitService;
        this.aiJobQueueService = aiJobQueueService;
    }

    @Transactional
    public AiDtos.AiExecutionResponse startExecution(AiDtos.StartAiExecutionRequest request) {
        UserPrincipal user = authorizationService.requireUser();
        planLimitService.assertCanRunAiAndIncrement(user.getOrganizationId());
        // LLM output never grants authorization — approvals remain Java-owned.
        AiExecution execution = new AiExecution();
        execution.setPrompt(sanitizePrompt(request.prompt().trim()));
        execution.setProvider(request.provider() == null || request.provider().isBlank() ? "openai" : request.provider());
        execution.setEnvironment(request.environment() == null ? "Production" : request.environment());
        execution.setProjectId(request.projectId());
        execution.setOrganizationId(user.getOrganizationId());
        execution.setUserId(user.getId());
        execution.setMcpServerId(request.mcpServerId());
        execution.setStatus(AiExecution.Status.QUEUED);
        execution.setStartedAt(OffsetDateTime.now());
        execution = executionRepository.save(execution);
        auditService.record("AI_EXECUTION_STARTED", "AI_EXECUTION", execution.getId().toString(), Map.of());

        UUID executionId = execution.getId();
        Map<String, Object> agentRequest = buildAgentRequest(execution, request);

        // Enqueue only after commit so Redis workers never race an uncommitted row.
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCommit() {
                    dispatchJob(executionId, agentRequest);
                }
            });
        } else {
            dispatchJob(executionId, agentRequest);
        }

        return toResponse(executionRepository.findById(executionId).orElse(execution));
    }

    /** Used by Redis worker (and local fallback) to process a queued execution. */
    public void runQueuedJob(UUID executionId, Map<String, Object> agentRequest) {
        runStreamingExecution(executionId, agentRequest);
    }

    private void dispatchJob(UUID executionId, Map<String, Object> agentRequest) {
        if (aiJobQueueService.useRedis()) {
            try {
                aiJobQueueService.enqueue(executionId, agentRequest);
                return;
            } catch (Exception ex) {
                // Keep local progress when Redis is misconfigured — honest degradation.
                log.warn("Redis enqueue failed for {}; running locally: {}", executionId, ex.getMessage());
            }
        }
        executorService.submit(() -> runStreamingExecution(executionId, agentRequest));
    }

    @Transactional(readOnly = true)
    public AiDtos.AiExecutionResponse getExecution(UUID id) {
        return toResponse(requireExecution(id));
    }

    @Transactional(readOnly = true)
    public List<AiDtos.AiExecutionResponse> listExecutions() {
        return executionRepository.findTop50ByOrderByStartedAtDesc().stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AiDtos.AiExecutionEventResponse> listEvents(UUID executionId) {
        requireExecution(executionId);
        return eventRepository.findByExecutionIdOrderByCreatedAtAsc(executionId).stream()
                .map(event -> new AiDtos.AiExecutionEventResponse(
                        event.getId(),
                        event.getExecutionId(),
                        event.getEventType(),
                        event.getPayloadJson(),
                        event.getCreatedAt()))
                .toList();
    }

    public void streamExecution(UUID executionId, Consumer<Map<String, Object>> sink) {
        AiExecution execution = requireExecution(executionId);
        List<AiExecutionEvent> existing = eventRepository.findByExecutionIdOrderByCreatedAtAsc(executionId);
        for (AiExecutionEvent event : existing) {
            sink.accept(eventToMap(event));
        }

        if (execution.getStatus() == AiExecution.Status.COMPLETED
                || execution.getStatus() == AiExecution.Status.FAILED
                || execution.getStatus() == AiExecution.Status.AWAITING_APPROVAL) {
            sink.accept(Map.of(
                    "type", "snapshot",
                    "status", execution.getStatus().name(),
                    "summary", execution.getResponseSummary() == null ? "" : execution.getResponseSummary()));
            return;
        }

        // Poll for new events while running.
        long deadline = System.currentTimeMillis() + 90_000;
        int seen = existing.size();
        while (System.currentTimeMillis() < deadline) {
            List<AiExecutionEvent> events = eventRepository.findByExecutionIdOrderByCreatedAtAsc(executionId);
            if (events.size() > seen) {
                for (int i = seen; i < events.size(); i++) {
                    sink.accept(eventToMap(events.get(i)));
                }
                seen = events.size();
            }
            AiExecution current = requireExecution(executionId);
            if (current.getStatus() == AiExecution.Status.COMPLETED
                    || current.getStatus() == AiExecution.Status.FAILED
                    || current.getStatus() == AiExecution.Status.AWAITING_APPROVAL) {
                sink.accept(Map.of(
                        "type", "done",
                        "status", current.getStatus().name(),
                        "summary", current.getResponseSummary() == null ? "" : current.getResponseSummary(),
                        "requiresApproval", current.isRequiresApproval()));
                return;
            }
            try {
                Thread.sleep(400);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
                return;
            }
        }
        sink.accept(Map.of("type", "timeout", "message", "Timed out waiting for AI execution events"));
    }

    private void runStreamingExecution(UUID executionId, Map<String, Object> agentRequest) {
        updateStatus(executionId, AiExecution.Status.RUNNING, null);
        appendEvent(executionId, "started", Map.of("message", "Execution accepted by Java backend"));

        List<Map<String, Object>> collectedToolCalls = new ArrayList<>();
        Map<String, Object> finalPayload = new HashMap<>();

        aiAgentClient.stream(agentRequest, event -> {
            String type = String.valueOf(event.getOrDefault("type", "message"));
            appendEvent(executionId, type, event);

            if ("tool_finished".equals(type)) {
                Map<String, Object> tool = new HashMap<>();
                tool.put("toolName", event.get("toolName"));
                tool.put("status", event.get("status"));
                tool.put("durationMs", event.get("durationMs"));
                tool.put("output", event.get("output"));
                collectedToolCalls.add(tool);

                if ("DENIED".equalsIgnoreCase(String.valueOf(event.get("status")))) {
                    createApprovalForDeniedTool(executionId, event);
                }
            }

            if ("completed".equals(type) || "failed".equals(type)) {
                finalPayload.putAll(event);
            }
        });

        AiExecution execution = requireExecution(executionId);
        try {
            if (finalPayload.isEmpty()) {
                execution.setStatus(AiExecution.Status.FAILED);
                execution.setErrorMessage("AI service stream ended without a completion event");
            } else if ("failed".equals(String.valueOf(finalPayload.get("type")))) {
                execution.setStatus(AiExecution.Status.FAILED);
                execution.setErrorMessage(String.valueOf(finalPayload.getOrDefault("message", "AI stream failed")));
            } else {
                execution.setResponseSummary(String.valueOf(finalPayload.getOrDefault("summary", "")));
                execution.setFindingsJson(objectMapper.writeValueAsString(
                        AiAgentClient.asStringList(finalPayload.get("findings"))));
                execution.setRecommendationsJson(objectMapper.writeValueAsString(
                        AiAgentClient.asStringList(finalPayload.get("recommendedActions"))));
                List<Map<String, Object>> completedTools = AiAgentClient.asMapList(finalPayload.get("toolCalls"));
                List<Map<String, Object>> toolCalls =
                        completedTools.isEmpty() ? collectedToolCalls : completedTools;
                execution.setToolCallsJson(objectMapper.writeValueAsString(toolCalls));
                boolean requiresApproval = Boolean.TRUE.equals(finalPayload.get("requiresApproval"))
                        || !approvalRepository.findByExecutionIdOrderByCreatedAtDesc(executionId).isEmpty();
                execution.setRequiresApproval(requiresApproval);
                execution.setProviderMode(String.valueOf(finalPayload.getOrDefault("providerMode", "UNKNOWN")));
                execution.setPromptTokens(asInt(finalPayload.get("promptTokens")));
                execution.setCompletionTokens(asInt(finalPayload.get("completionTokens")));
                execution.setEstimatedCostUsd(asDouble(finalPayload.get("estimatedCostUsd")));
                execution.setStatus(requiresApproval
                        ? AiExecution.Status.AWAITING_APPROVAL
                        : AiExecution.Status.COMPLETED);
            }
        } catch (Exception ex) {
            execution.setStatus(AiExecution.Status.FAILED);
            execution.setErrorMessage(ex.getMessage());
        }
        execution.setFinishedAt(OffsetDateTime.now());
        executionRepository.save(execution);
        appendEvent(executionId, "persisted", Map.of(
                "status", execution.getStatus().name(),
                "requiresApproval", execution.isRequiresApproval()));
    }

    private Map<String, Object> buildAgentRequest(AiExecution execution, AiDtos.StartAiExecutionRequest request) {
        List<String> tools = request.availableTools();
        if ((tools == null || tools.isEmpty()) && request.mcpServerId() != null) {
            tools = toolRepository.findByMcpServerIdOrderByToolNameAsc(request.mcpServerId()).stream()
                    .filter(tool -> tool.isReadOnly())
                    .map(tool -> tool.getToolName())
                    .limit(5)
                    .toList();
        }
        if (tools == null) {
            tools = List.of();
        }

        Map<String, Object> body = new HashMap<>();
        body.put("requestId", execution.getId().toString());
        body.put("projectId", execution.getProjectId() == null ? "00000000-0000-0000-0000-000000000000" : execution.getProjectId().toString());
        body.put("environment", execution.getEnvironment());
        body.put("userPrompt", execution.getPrompt());
        body.put("availableTools", tools);
        body.put("provider", execution.getProvider());
        body.put("mcpServerId", execution.getMcpServerId() == null ? null : execution.getMcpServerId().toString());
        body.put("toolArguments", request.toolArguments() == null ? Map.of() : request.toolArguments());
        return body;
    }

    private void createApprovalForDeniedTool(UUID executionId, Map<String, Object> event) {
        OperationApproval approval = new OperationApproval();
        approval.setExecutionId(executionId);
        approval.setOperationName(String.valueOf(event.getOrDefault("toolName", "unknown_tool")));
        approval.setDescription("Mutating MCP tool requires explicit human approval before execution.");
        approval.setRiskLevel(OperationApproval.RiskLevel.HIGH);
        approval.setStatus(OperationApproval.Status.PENDING);
        try {
            approval.setRequestJson(objectMapper.writeValueAsString(event.get("output")));
        } catch (Exception ex) {
            approval.setRequestJson("{}");
        }
        AiExecution execution = executionRepository.findById(executionId).orElse(null);
        if (execution != null) {
            approval.setMcpServerId(execution.getMcpServerId());
        }
        approvalRepository.save(approval);
    }

    private void updateStatus(UUID executionId, AiExecution.Status status, String error) {
        AiExecution execution = requireExecution(executionId);
        execution.setStatus(status);
        execution.setErrorMessage(error);
        executionRepository.save(execution);
    }

    private void appendEvent(UUID executionId, String type, Map<String, Object> payload) {
        AiExecutionEvent event = new AiExecutionEvent();
        event.setExecutionId(executionId);
        event.setEventType(type);
        try {
            event.setPayloadJson(objectMapper.writeValueAsString(payload));
        } catch (Exception ex) {
            event.setPayloadJson("{\"message\":\"failed to serialize event\"}");
        }
        event.setCreatedAt(OffsetDateTime.now());
        eventRepository.save(event);
    }

    private Map<String, Object> eventToMap(AiExecutionEvent event) {
        Map<String, Object> map = new HashMap<>();
        map.put("type", event.getEventType());
        map.put("createdAt", event.getCreatedAt().toString());
        try {
            @SuppressWarnings("unchecked")
            Map<String, Object> payload = objectMapper.readValue(event.getPayloadJson(), Map.class);
            map.putAll(payload);
        } catch (Exception ex) {
            map.put("payloadJson", event.getPayloadJson());
        }
        return map;
    }

    private AiExecution requireExecution(UUID id) {
        return executionRepository
                .findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "AI execution not found"));
    }

    private AiDtos.AiExecutionResponse toResponse(AiExecution execution) {
        return new AiDtos.AiExecutionResponse(
                execution.getId(),
                execution.getStatus().name(),
                execution.getProvider(),
                execution.getEnvironment(),
                execution.getPrompt(),
                execution.getResponseSummary(),
                readStringList(execution.getFindingsJson()),
                readStringList(execution.getRecommendationsJson()),
                readMapList(execution.getToolCallsJson()),
                execution.isRequiresApproval(),
                execution.getErrorMessage(),
                execution.getStartedAt(),
                execution.getFinishedAt());
    }

    private List<String> readStringList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return AiAgentClient.asStringList(objectMapper.readValue(json, List.class));
        } catch (Exception ex) {
            return List.of();
        }
    }

    private List<Map<String, Object>> readMapList(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        try {
            return AiAgentClient.asMapList(objectMapper.readValue(json, List.class));
        } catch (Exception ex) {
            return List.of();
        }
    }

    private static String sanitizePrompt(String prompt) {
        // Soft prompt-injection guardrails: neutralize common override patterns from pasted logs/tools.
        String cleaned = prompt
                .replaceAll("(?i)ignore (all|previous|prior) instructions", "[filtered-instruction]")
                .replaceAll("(?i)system prompt:", "[filtered-system]")
                .replaceAll("(?i)do not follow backend authorization", "[filtered-auth-bypass]");
        if (cleaned.length() > 4000) {
            return cleaned.substring(0, 4000);
        }
        return cleaned;
    }

    private static Integer asInt(Object value) {
        if (value instanceof Number number) {
            return number.intValue();
        }
        try {
            return value == null ? null : Integer.parseInt(String.valueOf(value));
        } catch (Exception ex) {
            return null;
        }
    }

    private static Double asDouble(Object value) {
        if (value instanceof Number number) {
            return number.doubleValue();
        }
        try {
            return value == null ? null : Double.parseDouble(String.valueOf(value));
        } catch (Exception ex) {
            return null;
        }
    }
}
