package com.devops.copilot.api.controller;

import com.devops.copilot.api.service.AuditService;
import com.devops.copilot.api.service.ObservabilityService;
import com.devops.copilot.domain.model.AuditLog;
import com.devops.copilot.security.UserPrincipal;
import java.util.List;
import java.util.Map;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/observability")
public class ObservabilityController {

    private final ObservabilityService observabilityService;
    private final AuditService auditService;

    public ObservabilityController(ObservabilityService observabilityService, AuditService auditService) {
        this.observabilityService = observabilityService;
        this.auditService = auditService;
    }

    @GetMapping("/dashboard")
    public Map<String, Object> dashboard() {
        return observabilityService.dashboard();
    }

    @GetMapping("/audit")
    public List<AuditLog> audit(@AuthenticationPrincipal UserPrincipal principal) {
        return auditService.recent(principal == null ? null : principal.getOrganizationId());
    }
}
