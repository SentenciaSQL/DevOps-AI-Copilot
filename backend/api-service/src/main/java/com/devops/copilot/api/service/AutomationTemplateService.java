package com.devops.copilot.api.service;

import com.devops.copilot.api.dto.AutomationDtos;
import com.devops.copilot.api.dto.LaunchDtos;
import com.devops.copilot.domain.model.AppUser;
import com.devops.copilot.domain.model.AutomationTemplate;
import com.devops.copilot.domain.repository.AutomationTemplateRepository;
import com.devops.copilot.security.UserPrincipal;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AutomationTemplateService {

    private final AutomationTemplateRepository templateRepository;
    private final AutomationService automationService;
    private final AuthorizationService authorizationService;
    private final ObjectMapper objectMapper;

    public AutomationTemplateService(
            AutomationTemplateRepository templateRepository,
            AutomationService automationService,
            AuthorizationService authorizationService,
            ObjectMapper objectMapper) {
        this.templateRepository = templateRepository;
        this.automationService = automationService;
        this.authorizationService = authorizationService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public List<LaunchDtos.AutomationTemplateResponse> list() {
        authorizationService.requireUser();
        return templateRepository.findByActiveTrueOrderBySortOrderAsc().stream().map(this::toResponse).toList();
    }

    @Transactional
    public AutomationDtos.AutomationRuleResponse apply(String code, LaunchDtos.ApplyTemplateRequest request) {
        UserPrincipal user = authorizationService.requireUser();
        authorizationService.requireRole(AppUser.GlobalRole.OWNER, AppUser.GlobalRole.ADMIN, AppUser.GlobalRole.OPERATOR);
        AutomationTemplate template = templateRepository
                .findByCodeIgnoreCase(code)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Template not found"));
        AutomationDtos.AutomationRuleRequest create = new AutomationDtos.AutomationRuleRequest(
                template.getName(),
                template.getDescription(),
                true,
                template.getTriggerType(),
                readMap(template.getTriggerConditionJson()),
                template.getActionType(),
                readMap(template.getActionConfigJson()),
                request == null ? null : request.projectId(),
                request == null ? null : request.mcpServerId(),
                request == null ? null : request.mcpToolName(),
                template.isRequireApproval());
        return automationService.create(create);
    }

    private LaunchDtos.AutomationTemplateResponse toResponse(AutomationTemplate template) {
        return new LaunchDtos.AutomationTemplateResponse(
                template.getId(),
                template.getCode(),
                template.getName(),
                template.getDescription(),
                template.getCategory(),
                template.getTriggerType(),
                template.getActionType(),
                template.isRequireApproval(),
                readMap(template.getTriggerConditionJson()),
                readMap(template.getActionConfigJson()));
    }

    private Map<String, Object> readMap(String json) {
        if (json == null || json.isBlank()) {
            return Map.of();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return Map.of();
        }
    }
}
