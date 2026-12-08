package com.devops.copilot.api.controller;

import com.devops.copilot.api.dto.IntelligenceDtos;
import com.devops.copilot.api.service.ApprovalWorkflowService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/approvals")
public class ApprovalController {

    private final ApprovalWorkflowService approvalWorkflowService;

    public ApprovalController(ApprovalWorkflowService approvalWorkflowService) {
        this.approvalWorkflowService = approvalWorkflowService;
    }

    @GetMapping
    public List<IntelligenceDtos.ApprovalResponse> list(@RequestParam(required = false) String status) {
        return approvalWorkflowService.list(status);
    }

    @PostMapping
    public IntelligenceDtos.ApprovalResponse create(@Valid @RequestBody IntelligenceDtos.CreateApprovalRequest request) {
        return approvalWorkflowService.create(request);
    }

    @PostMapping("/{id}/approve")
    public IntelligenceDtos.ApprovalResponse approve(
            @PathVariable UUID id, @RequestBody(required = false) IntelligenceDtos.ApprovalDecisionRequest request) {
        return approvalWorkflowService.approve(id, request == null ? new IntelligenceDtos.ApprovalDecisionRequest(null) : request);
    }

    @PostMapping("/{id}/reject")
    public IntelligenceDtos.ApprovalResponse reject(
            @PathVariable UUID id, @RequestBody(required = false) IntelligenceDtos.ApprovalDecisionRequest request) {
        return approvalWorkflowService.reject(id, request == null ? new IntelligenceDtos.ApprovalDecisionRequest(null) : request);
    }

    @PostMapping("/{id}/execute")
    public IntelligenceDtos.ApprovalResponse execute(@PathVariable UUID id) {
        return approvalWorkflowService.executeApproved(id);
    }
}
