package com.devops.copilot.api.controller;

import com.devops.copilot.api.dto.RcaDtos;
import com.devops.copilot.api.service.DeploymentAnalysisService;
import com.devops.copilot.api.service.RcaInvestigationService;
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
@RequestMapping("/api/v1/rca")
public class RcaController {

    private final RcaInvestigationService rcaInvestigationService;
    private final DeploymentAnalysisService deploymentAnalysisService;

    public RcaController(
            RcaInvestigationService rcaInvestigationService,
            DeploymentAnalysisService deploymentAnalysisService) {
        this.rcaInvestigationService = rcaInvestigationService;
        this.deploymentAnalysisService = deploymentAnalysisService;
    }

    @PostMapping("/investigate")
    public RcaDtos.RcaResponse investigate(@RequestBody RcaDtos.RcaRequest request) {
        return rcaInvestigationService.investigate(request);
    }

    @GetMapping("/investigations")
    public List<RcaDtos.InvestigationSummary> listInvestigations() {
        return rcaInvestigationService.list();
    }

    @GetMapping("/investigations/{id}")
    public RcaDtos.RcaResponse getInvestigation(@PathVariable UUID id) {
        return rcaInvestigationService.get(id);
    }

    @GetMapping("/investigations/related")
    public List<RcaDtos.InvestigationSummary> related(@RequestParam String service) {
        return rcaInvestigationService.related(service);
    }

    @PostMapping("/deployments/analyze")
    public RcaDtos.DeploymentAnalysisResponse analyzeDeployment(
            @RequestBody RcaDtos.DeploymentAnalysisRequest request) {
        return deploymentAnalysisService.analyze(request);
    }

    @GetMapping("/deployments")
    public List<RcaDtos.DeploymentAnalysisResponse> listDeployments() {
        return deploymentAnalysisService.list();
    }
}
