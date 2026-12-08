package com.devops.copilot.api.controller;

import com.devops.copilot.api.dto.AutomationDtos;
import com.devops.copilot.api.service.AutomationService;
import com.devops.copilot.domain.model.AutomationRule;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/automations")
public class AutomationController {

    private final AutomationService automationService;

    public AutomationController(AutomationService automationService) {
        this.automationService = automationService;
    }

    @GetMapping
    public List<AutomationDtos.AutomationRuleResponse> list() {
        return automationService.listRules();
    }

    @PostMapping
    public AutomationDtos.AutomationRuleResponse create(@RequestBody AutomationDtos.AutomationRuleRequest request) {
        return automationService.create(request);
    }

    @PutMapping("/{id}")
    public AutomationDtos.AutomationRuleResponse update(
            @PathVariable UUID id, @RequestBody AutomationDtos.AutomationRuleRequest request) {
        return automationService.update(id, request);
    }

    @PostMapping("/{id}/enable")
    public AutomationDtos.AutomationRuleResponse enable(@PathVariable UUID id) {
        return automationService.setEnabled(id, true);
    }

    @PostMapping("/{id}/disable")
    public AutomationDtos.AutomationRuleResponse disable(@PathVariable UUID id) {
        return automationService.setEnabled(id, false);
    }

    @DeleteMapping("/{id}")
    public void delete(@PathVariable UUID id) {
        automationService.delete(id);
    }

    @GetMapping("/runs")
    public List<AutomationDtos.AutomationRunResponse> runs(@RequestParam(required = false) UUID ruleId) {
        return automationService.listRuns(ruleId);
    }

    @PostMapping("/{id}/trigger")
    public AutomationDtos.AutomationRunResponse trigger(
            @PathVariable UUID id, @RequestBody(required = false) AutomationDtos.TriggerRequest request) {
        return automationService.trigger(id, request);
    }

    @PostMapping("/events/{triggerType}")
    public List<AutomationDtos.AutomationRunResponse> evaluateEvent(
            @PathVariable String triggerType, @RequestBody(required = false) Map<String, Object> payload) {
        return automationService.evaluateEvent(
                AutomationRule.TriggerType.valueOf(triggerType.trim().toUpperCase()), payload);
    }
}
