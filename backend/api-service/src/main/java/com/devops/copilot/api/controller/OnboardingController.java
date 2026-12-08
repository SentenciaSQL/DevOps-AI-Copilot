package com.devops.copilot.api.controller;

import com.devops.copilot.api.dto.LaunchDtos;
import com.devops.copilot.api.service.OnboardingService;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/onboarding")
public class OnboardingController {

    private final OnboardingService onboardingService;

    public OnboardingController(OnboardingService onboardingService) {
        this.onboardingService = onboardingService;
    }

    @GetMapping
    public LaunchDtos.OnboardingStatusResponse status() {
        return onboardingService.status();
    }

    @PostMapping("/steps")
    public LaunchDtos.OnboardingStatusResponse completeStep(@RequestBody LaunchDtos.CompleteStepRequest request) {
        return onboardingService.completeStep(request);
    }

    @GetMapping("/projects")
    public List<LaunchDtos.ProjectResponse> projects() {
        return onboardingService.listProjects();
    }

    @PostMapping("/projects")
    public LaunchDtos.ProjectResponse createProject(@RequestBody LaunchDtos.CreateProjectRequest request) {
        return onboardingService.createFirstProject(request);
    }
}
