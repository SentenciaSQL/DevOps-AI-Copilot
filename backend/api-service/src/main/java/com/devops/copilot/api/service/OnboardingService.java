package com.devops.copilot.api.service;

import com.devops.copilot.api.dto.LaunchDtos;
import com.devops.copilot.domain.model.AppUser;
import com.devops.copilot.domain.model.McpServer;
import com.devops.copilot.domain.model.Organization;
import com.devops.copilot.domain.model.Project;
import com.devops.copilot.domain.model.ProjectMembership;
import com.devops.copilot.domain.repository.AiExecutionRepository;
import com.devops.copilot.domain.repository.McpServerRepository;
import com.devops.copilot.domain.repository.OrganizationRepository;
import com.devops.copilot.domain.repository.ProjectMembershipRepository;
import com.devops.copilot.domain.repository.ProjectRepository;
import com.devops.copilot.security.UserPrincipal;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OnboardingService {

    private final OrganizationRepository organizationRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMembershipRepository membershipRepository;
    private final McpServerRepository mcpServerRepository;
    private final AiExecutionRepository aiExecutionRepository;
    private final AuthorizationService authorizationService;
    private final PlanLimitService planLimitService;
    private final AuditService auditService;
    private final ProductAnalyticsService analyticsService;
    private final ObjectMapper objectMapper;

    public OnboardingService(
            OrganizationRepository organizationRepository,
            ProjectRepository projectRepository,
            ProjectMembershipRepository membershipRepository,
            McpServerRepository mcpServerRepository,
            AiExecutionRepository aiExecutionRepository,
            AuthorizationService authorizationService,
            PlanLimitService planLimitService,
            AuditService auditService,
            ProductAnalyticsService analyticsService,
            ObjectMapper objectMapper) {
        this.organizationRepository = organizationRepository;
        this.projectRepository = projectRepository;
        this.membershipRepository = membershipRepository;
        this.mcpServerRepository = mcpServerRepository;
        this.aiExecutionRepository = aiExecutionRepository;
        this.authorizationService = authorizationService;
        this.planLimitService = planLimitService;
        this.auditService = auditService;
        this.analyticsService = analyticsService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public LaunchDtos.OnboardingStatusResponse status() {
        UserPrincipal user = authorizationService.requireUser();
        Organization org = organizationRepository.findById(user.getOrganizationId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found"));
        Map<String, Object> settings = readSettings(org);
        Map<String, Object> onboarding = asMap(settings.get("onboarding"));

        List<Project> projects = projectRepository.findByOrganizationIdOrderByNameAsc(user.getOrganizationId());
        boolean orgSetup = org.getName() != null && !org.getName().isBlank();
        boolean hasProject = !projects.isEmpty() || Boolean.TRUE.equals(onboarding.get("projectCreated"));
        boolean github = hasKind(user.getOrganizationId(), McpServer.Kind.GITHUB)
                || Boolean.TRUE.equals(onboarding.get("githubConnected"));
        boolean jenkins = hasKind(user.getOrganizationId(), McpServer.Kind.JENKINS)
                || Boolean.TRUE.equals(onboarding.get("jenkinsConnected"));
        boolean k8s = hasKind(user.getOrganizationId(), McpServer.Kind.KUBERNETES)
                || Boolean.TRUE.equals(onboarding.get("kubernetesConnected"));
        boolean aiTried = aiExecutionRepository.count() > 0
                || Boolean.TRUE.equals(onboarding.get("aiStarted"));

        List<LaunchDtos.OnboardingStep> steps = List.of(
                step("organization", "Organization setup", "Confirm your organization profile", orgSetup, "/organization"),
                step("project", "First project", "Create your first delivery project", hasProject, "/onboarding"),
                step("github", "GitHub connection", "Register a GitHub MCP server", github, "/marketplace"),
                step("jenkins", "Jenkins connection", "Register a Jenkins MCP server", jenkins, "/marketplace"),
                step("kubernetes", "Kubernetes connection", "Register a Kubernetes MCP server", k8s, "/marketplace"),
                step("ai", "Initial AI Copilot interaction", "Run your first Copilot prompt", aiTried, "/ai-copilot"));

        boolean completed = steps.stream().allMatch(LaunchDtos.OnboardingStep::done)
                || Boolean.TRUE.equals(onboarding.get("completed"));
        String current = steps.stream().filter(s -> !s.done()).map(LaunchDtos.OnboardingStep::id).findFirst().orElse("done");

        Map<String, Object> checklist = new LinkedHashMap<>();
        checklist.put("organization", orgSetup);
        checklist.put("project", hasProject);
        checklist.put("github", github);
        checklist.put("jenkins", jenkins);
        checklist.put("kubernetes", k8s);
        checklist.put("ai", aiTried);

        UUID firstProjectId = projects.isEmpty() ? null : projects.get(0).getId();
        return new LaunchDtos.OnboardingStatusResponse(completed, current, steps, firstProjectId, checklist);
    }

    @Transactional
    public LaunchDtos.OnboardingStatusResponse completeStep(LaunchDtos.CompleteStepRequest request) {
        UserPrincipal user = authorizationService.requireUser();
        authorizationService.requireRole(AppUser.GlobalRole.OWNER, AppUser.GlobalRole.ADMIN, AppUser.GlobalRole.OPERATOR);
        if (request == null || request.stepId() == null || request.stepId().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "stepId required");
        }
        Organization org = organizationRepository.findById(user.getOrganizationId()).orElseThrow();
        Map<String, Object> settings = readSettings(org);
        Map<String, Object> onboarding = new LinkedHashMap<>(asMap(settings.get("onboarding")));
        String step = request.stepId().trim().toLowerCase(Locale.ROOT);
        switch (step) {
            case "organization" -> onboarding.put("organizationConfirmed", true);
            case "project" -> onboarding.put("projectCreated", true);
            case "github" -> onboarding.put("githubConnected", true);
            case "jenkins" -> onboarding.put("jenkinsConnected", true);
            case "kubernetes" -> onboarding.put("kubernetesConnected", true);
            case "ai" -> onboarding.put("aiStarted", true);
            case "complete" -> onboarding.put("completed", true);
            default -> throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown step: " + step);
        }
        if (request.payload() != null) {
            onboarding.put(step + "Payload", request.payload());
        }
        settings.put("onboarding", onboarding);
        try {
            org.setSettingsJson(objectMapper.writeValueAsString(settings));
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unable to persist onboarding state");
        }
        organizationRepository.save(org);
        analyticsService.recordInternal(user, "onboarding_step_completed", "USER_ACTIVITY", Map.of("step", step));
        auditService.record("ONBOARDING_STEP", "ORGANIZATION", org.getId().toString(), Map.of("step", step));
        return status();
    }

    @Transactional
    public LaunchDtos.ProjectResponse createFirstProject(LaunchDtos.CreateProjectRequest request) {
        UserPrincipal user = authorizationService.requireUser();
        authorizationService.requireRole(AppUser.GlobalRole.OWNER, AppUser.GlobalRole.ADMIN, AppUser.GlobalRole.OPERATOR);
        planLimitService.assertCanAddProject(user.getOrganizationId());
        if (request == null || request.name() == null || request.name().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "name required");
        }
        String name = request.name().trim();
        String slug = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("(^-|-$)", "");
        if (slug.isBlank()) {
            slug = "project-" + UUID.randomUUID().toString().substring(0, 8);
        }
        Project project = new Project();
        project.setOrganizationId(user.getOrganizationId());
        project.setName(name);
        project.setSlug(slug);
        project.setDescription(request.description() == null ? "" : request.description().trim());
        project.setCreatedAt(OffsetDateTime.now());
        project = projectRepository.save(project);

        ProjectMembership membership = new ProjectMembership();
        membership.setProjectId(project.getId());
        membership.setUserId(user.getId());
        membership.setRole(ProjectMembership.Role.OWNER);
        membershipRepository.save(membership);

        completeStep(new LaunchDtos.CompleteStepRequest("project", Map.of("projectId", project.getId().toString())));
        analyticsService.recordInternal(user, "project_created", "USER_ACTIVITY", Map.of("projectId", project.getId().toString()));
        return new LaunchDtos.ProjectResponse(
                project.getId(), project.getName(), project.getSlug(), project.getDescription(), project.getCreatedAt());
    }

    @Transactional(readOnly = true)
    public List<LaunchDtos.ProjectResponse> listProjects() {
        UserPrincipal user = authorizationService.requireUser();
        return projectRepository.findByOrganizationIdOrderByNameAsc(user.getOrganizationId()).stream()
                .map(p -> new LaunchDtos.ProjectResponse(
                        p.getId(), p.getName(), p.getSlug(), p.getDescription(), p.getCreatedAt()))
                .toList();
    }

    private boolean hasKind(UUID orgId, McpServer.Kind kind) {
        return mcpServerRepository.findAll().stream()
                .anyMatch(server -> kind == server.getKind()
                        && (orgId.equals(server.getOrganizationId()) || server.getOrganizationId() == null)
                        && server.isEnabled());
    }

    private LaunchDtos.OnboardingStep step(String id, String title, String description, boolean done, String path) {
        return new LaunchDtos.OnboardingStep(id, title, description, done, path);
    }

    private Map<String, Object> readSettings(Organization org) {
        if (org.getSettingsJson() == null || org.getSettingsJson().isBlank()) {
            return new LinkedHashMap<>();
        }
        try {
            return objectMapper.readValue(org.getSettingsJson(), new TypeReference<>() {});
        } catch (Exception ex) {
            return new LinkedHashMap<>();
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> asMap(Object value) {
        if (value instanceof Map<?, ?> map) {
            return new LinkedHashMap<>((Map<String, Object>) map);
        }
        return new LinkedHashMap<>();
    }
}
