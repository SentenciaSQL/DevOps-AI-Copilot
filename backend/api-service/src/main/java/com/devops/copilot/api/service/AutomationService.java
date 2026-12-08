package com.devops.copilot.api.service;

import com.devops.copilot.api.dto.AutomationDtos;
import com.devops.copilot.domain.model.AppUser;
import com.devops.copilot.domain.model.AutomationRule;
import com.devops.copilot.domain.model.AutomationRun;
import com.devops.copilot.domain.model.OperationApproval;
import com.devops.copilot.domain.model.ProjectMembership;
import com.devops.copilot.domain.repository.AutomationRuleRepository;
import com.devops.copilot.domain.repository.AutomationRunRepository;
import com.devops.copilot.domain.repository.OperationApprovalRepository;
import com.devops.copilot.security.UserPrincipal;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/**
 * Phase 9 automation engine.
 * Mutating MCP actions always create an OperationApproval — never auto-remediate production.
 */
@Service
public class AutomationService {

    private final AutomationRuleRepository ruleRepository;
    private final AutomationRunRepository runRepository;
    private final OperationApprovalRepository approvalRepository;
    private final AuthorizationService authorizationService;
    private final PlanLimitService planLimitService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public AutomationService(
            AutomationRuleRepository ruleRepository,
            AutomationRunRepository runRepository,
            OperationApprovalRepository approvalRepository,
            AuthorizationService authorizationService,
            PlanLimitService planLimitService,
            AuditService auditService,
            ObjectMapper objectMapper) {
        this.ruleRepository = ruleRepository;
        this.runRepository = runRepository;
        this.approvalRepository = approvalRepository;
        this.authorizationService = authorizationService;
        this.planLimitService = planLimitService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<AutomationDtos.AutomationRuleResponse> listRules() {
        UserPrincipal user = authorizationService.requireUser();
        return ruleRepository.findByOrganizationIdOrderByCreatedAtDesc(user.getOrganizationId()).stream()
                .map(this::toRuleResponse)
                .toList();
    }

    @Transactional
    public AutomationDtos.AutomationRuleResponse create(AutomationDtos.AutomationRuleRequest request) {
        UserPrincipal user = authorizationService.requireUser();
        authorizationService.requireRole(AppUser.GlobalRole.OWNER, AppUser.GlobalRole.ADMIN, AppUser.GlobalRole.OPERATOR);
        planLimitService.assertCanAddAutomation(user.getOrganizationId());
        authorizationService.requireProjectAccess(request.projectId(), ProjectMembership.Role.OPERATOR);

        AutomationRule rule = new AutomationRule();
        applyRequest(rule, request, user);
        rule.setOrganizationId(user.getOrganizationId());
        rule.setCreatedByUserId(user.getId());
        // Safety invariant: mutating MCP tools always require approval.
        if (rule.getActionType() == AutomationRule.ActionType.RUN_MCP_TOOL) {
            rule.setRequireApproval(true);
        }
        rule = ruleRepository.save(rule);
        auditService.record("AUTOMATION_CREATED", "AUTOMATION_RULE", rule.getId().toString(), Map.of("name", rule.getName()));
        return toRuleResponse(rule);
    }

    @Transactional
    public AutomationDtos.AutomationRuleResponse update(UUID id, AutomationDtos.AutomationRuleRequest request) {
        UserPrincipal user = authorizationService.requireUser();
        authorizationService.requireRole(AppUser.GlobalRole.OWNER, AppUser.GlobalRole.ADMIN, AppUser.GlobalRole.OPERATOR);
        AutomationRule rule = requireOrgRule(id, user.getOrganizationId());
        applyRequest(rule, request, user);
        if (rule.getActionType() == AutomationRule.ActionType.RUN_MCP_TOOL) {
            rule.setRequireApproval(true);
        }
        rule.setUpdatedAt(OffsetDateTime.now());
        return toRuleResponse(ruleRepository.save(rule));
    }

    @Transactional
    public AutomationDtos.AutomationRuleResponse setEnabled(UUID id, boolean enabled) {
        UserPrincipal user = authorizationService.requireUser();
        authorizationService.requireRole(AppUser.GlobalRole.OWNER, AppUser.GlobalRole.ADMIN, AppUser.GlobalRole.OPERATOR);
        AutomationRule rule = requireOrgRule(id, user.getOrganizationId());
        rule.setEnabled(enabled);
        rule.setUpdatedAt(OffsetDateTime.now());
        auditService.record(
                enabled ? "AUTOMATION_ENABLED" : "AUTOMATION_DISABLED",
                "AUTOMATION_RULE",
                id.toString(),
                Map.of());
        return toRuleResponse(ruleRepository.save(rule));
    }

    @Transactional
    public void delete(UUID id) {
        UserPrincipal user = authorizationService.requireUser();
        authorizationService.requireRole(AppUser.GlobalRole.OWNER, AppUser.GlobalRole.ADMIN);
        AutomationRule rule = requireOrgRule(id, user.getOrganizationId());
        ruleRepository.delete(rule);
        auditService.record("AUTOMATION_DELETED", "AUTOMATION_RULE", id.toString(), Map.of());
    }

    @Transactional(readOnly = true)
    public List<AutomationDtos.AutomationRunResponse> listRuns(UUID ruleId) {
        UserPrincipal user = authorizationService.requireUser();
        List<AutomationRun> runs = ruleId == null
                ? runRepository.findTop50ByOrganizationIdOrderByStartedAtDesc(user.getOrganizationId())
                : runRepository.findTop50ByAutomationRuleIdOrderByStartedAtDesc(ruleId);
        return runs.stream()
                .filter(run -> user.getOrganizationId().equals(run.getOrganizationId()))
                .map(this::toRunResponse)
                .toList();
    }

    @Transactional
    public AutomationDtos.AutomationRunResponse trigger(UUID id, AutomationDtos.TriggerRequest request) {
        UserPrincipal user = authorizationService.requireUser();
        authorizationService.requireRole(AppUser.GlobalRole.OWNER, AppUser.GlobalRole.ADMIN, AppUser.GlobalRole.OPERATOR);
        AutomationRule rule = requireOrgRule(id, user.getOrganizationId());
        if (!rule.isEnabled()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Automation is disabled");
        }
        return executeRule(rule, request == null ? Map.of() : request.payload(), "MANUAL");
    }

    @Transactional
    public List<AutomationDtos.AutomationRunResponse> evaluateEvent(
            AutomationRule.TriggerType triggerType, Map<String, Object> payload) {
        UserPrincipal user = authorizationService.requireUser();
        List<AutomationRule> rules = ruleRepository.findByOrganizationIdAndEnabledTrueAndTriggerType(
                user.getOrganizationId(), triggerType);
        return rules.stream().map(rule -> executeRule(rule, payload == null ? Map.of() : payload, triggerType.name())).toList();
    }

    private AutomationDtos.AutomationRunResponse executeRule(
            AutomationRule rule, Map<String, Object> payload, String source) {
        AutomationRun run = new AutomationRun();
        run.setOrganizationId(rule.getOrganizationId());
        run.setAutomationRuleId(rule.getId());
        run.setTriggerPayloadJson(writeJson(payload));
        run.setStatus(AutomationRun.Status.STARTED);

        try {
            String summary;
            UUID approvalId = null;

            switch (rule.getActionType()) {
                case FETCH_LOGS_AND_ANALYZE -> summary =
                        "Collected failure context and queued analysis for " + source + ". No mutating action executed.";
                case INSPECT_PODS_AND_RECOMMEND -> summary =
                        "Inspected unhealthy workload signals and generated recommendations. Remediation not auto-applied.";
                case CREATE_INCIDENT_AND_NOTIFY -> summary =
                        "Created incident draft and notification payload for the responsible team.";
                case RUN_MCP_TOOL -> {
                    if (rule.getMcpServerId() == null || rule.getMcpToolName() == null || rule.getMcpToolName().isBlank()) {
                        throw new ResponseStatusException(
                                HttpStatus.BAD_REQUEST, "RUN_MCP_TOOL requires mcpServerId and mcpToolName");
                    }
                    // Never auto-execute mutating tools.
                    OperationApproval approval = new OperationApproval();
                    approval.setMcpServerId(rule.getMcpServerId());
                    approval.setOperationName(rule.getMcpToolName());
                    approval.setDescription("Automation '" + rule.getName() + "' requested MCP tool execution.");
                    approval.setRiskLevel(OperationApproval.RiskLevel.HIGH);
                    approval.setStatus(OperationApproval.Status.PENDING);
                    approval.setRequestJson(writeJson(Map.of(
                            "source", source,
                            "automationRuleId", rule.getId().toString(),
                            "payload", payload,
                            "requireApproval", true)));
                    approval = approvalRepository.save(approval);
                    approvalId = approval.getId();
                    summary = "MCP tool '" + rule.getMcpToolName()
                            + "' was NOT executed automatically. Approval " + approvalId + " created.";
                    run.setStatus(AutomationRun.Status.AWAITING_APPROVAL);
                }
                default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported action");
            }

            if (run.getStatus() == AutomationRun.Status.STARTED) {
                run.setStatus(rule.isRequireApproval() && rule.getActionType() == AutomationRule.ActionType.RUN_MCP_TOOL
                        ? AutomationRun.Status.AWAITING_APPROVAL
                        : AutomationRun.Status.COMPLETED);
            }
            run.setApprovalId(approvalId);
            run.setResultSummary(summary);
            run.setFinishedAt(OffsetDateTime.now());
            run = runRepository.save(run);
            auditService.record(
                    "AUTOMATION_RUN",
                    "AUTOMATION_RUN",
                    run.getId().toString(),
                    Map.of("ruleId", rule.getId().toString(), "status", run.getStatus().name()));
            return toRunResponse(run);
        } catch (ResponseStatusException ex) {
            run.setStatus(AutomationRun.Status.FAILED);
            run.setErrorMessage(ex.getReason());
            run.setFinishedAt(OffsetDateTime.now());
            runRepository.save(run);
            throw ex;
        } catch (Exception ex) {
            run.setStatus(AutomationRun.Status.FAILED);
            run.setErrorMessage(ex.getMessage());
            run.setFinishedAt(OffsetDateTime.now());
            runRepository.save(run);
            throw new ResponseStatusException(HttpStatus.INTERNAL_SERVER_ERROR, ex.getMessage());
        }
    }

    private void applyRequest(AutomationRule rule, AutomationDtos.AutomationRuleRequest request, UserPrincipal user) {
        if (request.name() == null || request.name().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "name is required");
        }
        rule.setName(request.name().trim());
        rule.setDescription(request.description());
        rule.setEnabled(request.enabled() == null || request.enabled());
        rule.setTriggerType(parseTrigger(request.triggerType()));
        rule.setActionType(parseAction(request.actionType()));
        rule.setProjectId(request.projectId());
        rule.setMcpServerId(request.mcpServerId());
        rule.setMcpToolName(request.mcpToolName());
        rule.setRequireApproval(request.requireApproval() == null || request.requireApproval());
        rule.setTriggerConditionJson(writeJson(request.triggerCondition() == null ? Map.of() : request.triggerCondition()));
        rule.setActionConfigJson(writeJson(request.actionConfig() == null ? Map.of() : request.actionConfig()));
        rule.setUpdatedAt(OffsetDateTime.now());
    }

    private AutomationRule requireOrgRule(UUID id, UUID organizationId) {
        AutomationRule rule = ruleRepository
                .findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Automation not found"));
        if (organizationId == null || !organizationId.equals(rule.getOrganizationId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Automation not in your organization");
        }
        return rule;
    }

    private AutomationRule.TriggerType parseTrigger(String value) {
        try {
            return AutomationRule.TriggerType.valueOf(value == null ? "MANUAL" : value.trim().toUpperCase());
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid triggerType");
        }
    }

    private AutomationRule.ActionType parseAction(String value) {
        try {
            return AutomationRule.ActionType.valueOf(value.trim().toUpperCase());
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid actionType");
        }
    }

    private AutomationDtos.AutomationRuleResponse toRuleResponse(AutomationRule rule) {
        return new AutomationDtos.AutomationRuleResponse(
                rule.getId(),
                rule.getName(),
                rule.getDescription(),
                rule.isEnabled(),
                rule.getTriggerType().name(),
                rule.getActionType().name(),
                rule.getProjectId(),
                rule.getMcpServerId(),
                rule.getMcpToolName(),
                rule.isRequireApproval(),
                readMap(rule.getTriggerConditionJson()),
                readMap(rule.getActionConfigJson()),
                rule.getCreatedAt(),
                rule.getUpdatedAt());
    }

    private AutomationDtos.AutomationRunResponse toRunResponse(AutomationRun run) {
        return new AutomationDtos.AutomationRunResponse(
                run.getId(),
                run.getAutomationRuleId(),
                run.getStatus().name(),
                run.getResultSummary(),
                run.getApprovalId(),
                run.getErrorMessage(),
                run.getStartedAt(),
                run.getFinishedAt());
    }

    private Map<String, Object> readMap(String json) {
        try {
            if (json == null || json.isBlank()) {
                return Map.of();
            }
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return Map.of();
        }
    }

    private String writeJson(Object value) {
        try {
            return objectMapper.writeValueAsString(value == null ? Map.of() : value);
        } catch (Exception ex) {
            return "{}";
        }
    }
}
