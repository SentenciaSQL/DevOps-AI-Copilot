package com.devops.copilot.api.service;

import com.devops.copilot.api.dto.IntelligenceDtos;
import com.devops.copilot.api.dto.McpDtos;
import com.devops.copilot.domain.model.OperationApproval;
import com.devops.copilot.domain.repository.OperationApprovalRepository;
import com.fasterxml.jackson.core.type.TypeReference;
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
public class ApprovalWorkflowService {

    private final OperationApprovalRepository approvalRepository;
    private final McpIntegrationService mcpIntegrationService;
    private final ObjectMapper objectMapper;

    public ApprovalWorkflowService(
            OperationApprovalRepository approvalRepository,
            McpIntegrationService mcpIntegrationService,
            ObjectMapper objectMapper) {
        this.approvalRepository = approvalRepository;
        this.mcpIntegrationService = mcpIntegrationService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<IntelligenceDtos.ApprovalResponse> list(String status) {
        List<OperationApproval> approvals;
        if (status == null || status.isBlank()) {
            approvals = approvalRepository.findTop50ByOrderByCreatedAtDesc();
        } else {
            approvals = approvalRepository.findByStatusOrderByCreatedAtDesc(
                    OperationApproval.Status.valueOf(status.toUpperCase()));
        }
        return approvals.stream().map(this::toResponse).toList();
    }

    @Transactional
    public IntelligenceDtos.ApprovalResponse create(IntelligenceDtos.CreateApprovalRequest request) {
        OperationApproval approval = new OperationApproval();
        approval.setExecutionId(request.executionId());
        approval.setMcpServerId(request.mcpServerId());
        approval.setOperationName(request.operationName());
        approval.setDescription(request.description());
        approval.setRiskLevel(parseRisk(request.riskLevel()));
        approval.setStatus(OperationApproval.Status.PENDING);
        try {
            approval.setRequestJson(objectMapper.writeValueAsString(
                    request.requestPayload() == null ? Map.of() : request.requestPayload()));
        } catch (Exception ex) {
            approval.setRequestJson("{}");
        }
        return toResponse(approvalRepository.save(approval));
    }

    @Transactional
    public IntelligenceDtos.ApprovalResponse approve(UUID id, IntelligenceDtos.ApprovalDecisionRequest request) {
        OperationApproval approval = requirePending(id);
        approval.setStatus(OperationApproval.Status.APPROVED);
        approval.setDecidedAt(OffsetDateTime.now());
        return toResponse(approvalRepository.save(approval));
    }

    @Transactional
    public IntelligenceDtos.ApprovalResponse reject(UUID id, IntelligenceDtos.ApprovalDecisionRequest request) {
        OperationApproval approval = requirePending(id);
        approval.setStatus(OperationApproval.Status.REJECTED);
        approval.setDecidedAt(OffsetDateTime.now());
        return toResponse(approvalRepository.save(approval));
    }

    /**
     * Executes an approved mutating operation through Java MCP authorization.
     * If no MCP server/tool is available, returns an explicit failure and keeps audit state honest.
     */
    @Transactional
    public IntelligenceDtos.ApprovalResponse executeApproved(UUID id) {
        OperationApproval approval = approvalRepository
                .findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Approval not found"));

        if (approval.getStatus() != OperationApproval.Status.APPROVED) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Only APPROVED operations can be executed");
        }
        if (approval.getMcpServerId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.UNPROCESSABLE_ENTITY,
                    "No MCP server linked to this approval; cannot execute a live mutating tool");
        }

        Map<String, Object> arguments = Map.of();
        try {
            arguments = objectMapper.readValue(approval.getRequestJson(), new TypeReference<>() {});
        } catch (Exception ignored) {
            // keep empty arguments
        }

        McpDtos.ExecuteToolResponse result = mcpIntegrationService.executeTool(
                approval.getMcpServerId(),
                approval.getOperationName(),
                new McpDtos.ExecuteToolRequest(arguments, true));

        if (!"SUCCESS".equalsIgnoreCase(result.status())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_GATEWAY,
                    "Approved operation execution failed: "
                            + (result.errorMessage() == null ? result.status() : result.errorMessage()));
        }

        approval.setStatus(OperationApproval.Status.EXECUTED);
        approval.setDecidedAt(OffsetDateTime.now());
        return toResponse(approvalRepository.save(approval));
    }

    private OperationApproval requirePending(UUID id) {
        OperationApproval approval = approvalRepository
                .findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Approval not found"));
        if (approval.getStatus() != OperationApproval.Status.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Approval is not pending");
        }
        return approval;
    }

    private IntelligenceDtos.ApprovalResponse toResponse(OperationApproval approval) {
        return new IntelligenceDtos.ApprovalResponse(
                approval.getId(),
                approval.getExecutionId(),
                approval.getMcpServerId(),
                approval.getOperationName(),
                approval.getDescription(),
                approval.getRiskLevel().name(),
                approval.getStatus().name(),
                approval.getRequestJson(),
                approval.getCreatedAt() == null ? null : approval.getCreatedAt().toString(),
                approval.getDecidedAt() == null ? null : approval.getDecidedAt().toString());
    }

    private static OperationApproval.RiskLevel parseRisk(String value) {
        if (value == null || value.isBlank()) {
            return OperationApproval.RiskLevel.HIGH;
        }
        return OperationApproval.RiskLevel.valueOf(value.toUpperCase());
    }
}
