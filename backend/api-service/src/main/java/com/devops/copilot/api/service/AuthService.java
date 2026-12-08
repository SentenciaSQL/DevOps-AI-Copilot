package com.devops.copilot.api.service;

import com.devops.copilot.api.dto.AuthDtos;
import com.devops.copilot.domain.model.AppUser;
import com.devops.copilot.domain.model.EnvironmentEntity;
import com.devops.copilot.domain.model.Organization;
import com.devops.copilot.domain.model.Project;
import com.devops.copilot.domain.model.ProjectMembership;
import com.devops.copilot.domain.repository.AppUserRepository;
import com.devops.copilot.domain.repository.EnvironmentRepository;
import com.devops.copilot.domain.repository.OrganizationRepository;
import com.devops.copilot.domain.repository.ProjectMembershipRepository;
import com.devops.copilot.domain.repository.ProjectRepository;
import com.devops.copilot.security.JwtService;
import com.devops.copilot.security.UserPrincipal;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthService {

    private final AppUserRepository userRepository;
    private final OrganizationRepository organizationRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMembershipRepository membershipRepository;
    private final EnvironmentRepository environmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AuditService auditService;
    private final AuthorizationService authorizationService;
    private final SubscriptionBillingService subscriptionBillingService;

    public AuthService(
            AppUserRepository userRepository,
            OrganizationRepository organizationRepository,
            ProjectRepository projectRepository,
            ProjectMembershipRepository membershipRepository,
            EnvironmentRepository environmentRepository,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            AuditService auditService,
            AuthorizationService authorizationService,
            SubscriptionBillingService subscriptionBillingService) {
        this.userRepository = userRepository;
        this.organizationRepository = organizationRepository;
        this.projectRepository = projectRepository;
        this.membershipRepository = membershipRepository;
        this.environmentRepository = environmentRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.auditService = auditService;
        this.authorizationService = authorizationService;
        this.subscriptionBillingService = subscriptionBillingService;
    }

    @Transactional
    public AuthDtos.AuthResponse register(AuthDtos.RegisterRequest request) {
        if (request.email() == null || request.password() == null || request.password().length() < 8) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Valid email and password (8+) required");
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Email already registered");
        }

        Organization org = new Organization();
        String orgName = request.organizationName() == null || request.organizationName().isBlank()
                ? "Default Org"
                : request.organizationName().trim();
        org.setName(orgName);
        org.setSlug(slugify(orgName) + "-" + UUID.randomUUID().toString().substring(0, 8));
        org = organizationRepository.save(org);

        AppUser user = new AppUser();
        user.setEmail(email);
        user.setDisplayName(request.displayName() == null || request.displayName().isBlank()
                ? email
                : request.displayName().trim());
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setGlobalRole(AppUser.GlobalRole.OWNER);
        user.setOrganizationId(org.getId());
        user = userRepository.save(user);

        Project project = new Project();
        project.setName("Default Project");
        project.setSlug("default");
        project.setDescription("Initial project created at registration");
        project.setOrganizationId(org.getId());
        project = projectRepository.save(project);

        ProjectMembership membership = new ProjectMembership();
        membership.setProjectId(project.getId());
        membership.setUserId(user.getId());
        membership.setRole(ProjectMembership.Role.OWNER);
        membershipRepository.save(membership);

        for (String env : new String[] {"DEV", "STAGING", "PRODUCTION"}) {
            EnvironmentEntity environment = new EnvironmentEntity();
            environment.setProjectId(project.getId());
            environment.setName(env);
            environment.setActive(true);
            environmentRepository.save(environment);
        }

        subscriptionBillingService.ensureFreeSubscription(org.getId());
        auditService.record("USER_REGISTERED", "USER", user.getId().toString(), Map.of("email", email));
        return toAuthResponse(user, org);
    }

    @Transactional
    public AuthDtos.AuthResponse login(AuthDtos.LoginRequest request) {
        AppUser user = userRepository
                .findByEmailIgnoreCase(request.email() == null ? "" : request.email().trim())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials"));
        if (!user.isEnabled() || !passwordEncoder.matches(request.password(), user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Invalid credentials");
        }
        Organization org = user.getOrganizationId() == null
                ? null
                : organizationRepository.findById(user.getOrganizationId()).orElse(null);
        auditService.record("USER_LOGIN", "USER", user.getId().toString(), Map.of("email", user.getEmail()));
        return toAuthResponse(user, org);
    }

    @Transactional(readOnly = true)
    public AuthDtos.MeResponse me() {
        UserPrincipal principal = authorizationService.requireUser();
        return new AuthDtos.MeResponse(
                principal.getId(),
                principal.getUsername(),
                principal.getDisplayName(),
                principal.getRole(),
                principal.getOrganizationId());
    }

    private AuthDtos.AuthResponse toAuthResponse(AppUser user, Organization org) {
        String token = jwtService.issueToken(
                user.getId(),
                user.getEmail(),
                user.getGlobalRole().name(),
                user.getOrganizationId());
        return new AuthDtos.AuthResponse(
                token,
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getGlobalRole().name(),
                user.getOrganizationId(),
                org == null ? null : org.getName());
    }

    private static String slugify(String value) {
        return value.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "-").replaceAll("^-|-$", "");
    }
}
