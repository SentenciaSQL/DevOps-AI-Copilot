package com.devops.copilot.api.controller;

import com.devops.copilot.api.dto.IntelligenceDtos;
import com.devops.copilot.api.service.DevOpsIntelligenceService;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/intelligence")
public class IntelligenceController {

    private final DevOpsIntelligenceService intelligenceService;

    public IntelligenceController(DevOpsIntelligenceService intelligenceService) {
        this.intelligenceService = intelligenceService;
    }

    @PostMapping("/pipelines/analyze")
    public IntelligenceDtos.AnalysisResponse analyzePipeline(@RequestBody IntelligenceDtos.AnalysisRequest request) {
        return intelligenceService.analyzePipeline(request);
    }

    @PostMapping("/kubernetes/health")
    public IntelligenceDtos.AnalysisResponse analyzeKubernetes(@RequestBody IntelligenceDtos.AnalysisRequest request) {
        return intelligenceService.analyzeKubernetes(request);
    }

    @PostMapping("/logs/investigate")
    public IntelligenceDtos.AnalysisResponse investigateLogs(@RequestBody IntelligenceDtos.AnalysisRequest request) {
        return intelligenceService.investigateLogs(request);
    }

    @PostMapping("/incidents/investigate")
    public IntelligenceDtos.AnalysisResponse investigateIncident(@RequestBody IntelligenceDtos.AnalysisRequest request) {
        return intelligenceService.investigateIncident(request);
    }
}
