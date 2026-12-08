package com.devops.copilot.api.controller;

import com.devops.copilot.api.dto.AutomationDtos;
import com.devops.copilot.api.dto.LaunchDtos;
import com.devops.copilot.api.service.AutomationTemplateService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/automation-templates")
public class AutomationTemplateController {

    private final AutomationTemplateService automationTemplateService;

    public AutomationTemplateController(AutomationTemplateService automationTemplateService) {
        this.automationTemplateService = automationTemplateService;
    }

    @GetMapping
    public List<LaunchDtos.AutomationTemplateResponse> list() {
        return automationTemplateService.list();
    }

    @PostMapping("/{code}/apply")
    public AutomationDtos.AutomationRuleResponse apply(
            @PathVariable String code, @RequestBody(required = false) LaunchDtos.ApplyTemplateRequest request) {
        return automationTemplateService.apply(code, request);
    }
}
