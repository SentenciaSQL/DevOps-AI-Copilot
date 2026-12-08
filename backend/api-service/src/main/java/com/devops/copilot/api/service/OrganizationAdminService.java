package com.devops.copilot.api.service;

import com.devops.copilot.api.dto.TenancyDtos;
import com.devops.copilot.domain.model.AppUser;
import com.devops.copilot.domain.model.Organization;
import com.devops.copilot.domain.model.OrganizationInvitation;
import com.devops.copilot.domain.repository.AppUserRepository;
import com.devops.copilot.domain.repository.OrganizationInvitationRepository;
import com.devops.copilot.domain.repository.OrganizationRepository;
import com.devops.copilot.security.UserPrincipal;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
public class OrganizationAdminService {

    private final OrganizationRepository organizationRepository;
    private final AppUserRepository userRepository;
    private final OrganizationInvitationRepository invitationRepository;
    private final AuthorizationService authorizationService;
    private final PlanLimitService planLimitService;
    private final AuditService auditService;
    private final ObjectMapper objectMapper;

    public OrganizationAdminService(
            OrganizationRepository organizationRepository,
            AppUserRepository userRepository,
            OrganizationInvitationRepository invitationRepository,
            AuthorizationService authorizationService,
            PlanLimitService planLimitService,
            AuditService auditService,
            ObjectMapper objectMapper) {
        this.organizationRepository = organizationRepository;
        this.userRepository = userRepository;
        this.invitationRepository = invitationRepository;
        this.authorizationService = authorizationService;
        this.planLimitService = planLimitService;
        this.auditService = auditService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public TenancyDtos.OrganizationResponse currentOrg() {
        UserPrincipal user = authorizationService.requireUser();
        Organization org = requireOrg(user.getOrganizationId());
        return toOrg(org);
    }

    @Transactional
    public TenancyDtos.OrganizationResponse update(TenancyDtos.UpdateOrganizationRequest request) {
        UserPrincipal user = authorizationService.requireUser();
        authorizationService.requireRole(AppUser.GlobalRole.OWNER, AppUser.GlobalRole.ADMIN);
        Organization org = requireOrg(user.getOrganizationId());
        if (request.name() != null && !request.name().isBlank()) {
            org.setName(request.name().trim());
        }
        if (request.settings() != null) {
            try {
                org.setSettingsJson(objectMapper.writeValueAsString(request.settings()));
            } catch (Exception ex) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid settings JSON");
            }
        }
        Organization saved = organizationRepository.save(org);
        auditService.record("ORG_UPDATED", "ORGANIZATION", saved.getId().toString(), Map.of());
        return toOrg(saved);
    }

    @Transactional(readOnly = true)
    public List<TenancyDtos.MemberResponse> members() {
        UserPrincipal user = authorizationService.requireUser();
        return userRepository.findByOrganizationIdOrderByCreatedAtAsc(user.getOrganizationId()).stream()
                .map(member -> new TenancyDtos.MemberResponse(
                        member.getId(),
                        member.getEmail(),
                        member.getDisplayName(),
                        member.getGlobalRole().name(),
                        member.isEnabled()))
                .toList();
    }

    @Transactional
    public TenancyDtos.InvitationResponse invite(TenancyDtos.InviteRequest request) {
        UserPrincipal user = authorizationService.requireUser();
        authorizationService.requireRole(AppUser.GlobalRole.OWNER, AppUser.GlobalRole.ADMIN);
        planLimitService.assertCanAddUser(user.getOrganizationId());
        if (request.email() == null || request.email().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "email required");
        }
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        AppUser.GlobalRole role;
        try {
            role = AppUser.GlobalRole.valueOf(
                    request.role() == null ? "VIEWER" : request.role().trim().toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Invalid role");
        }

        OrganizationInvitation invitation = new OrganizationInvitation();
        invitation.setOrganizationId(user.getOrganizationId());
        invitation.setEmail(email);
        invitation.setRole(role);
        invitation.setToken(UUID.randomUUID().toString().replace("-", ""));
        invitation.setStatus(OrganizationInvitation.Status.PENDING);
        invitation.setInvitedByUserId(user.getId());
        invitation = invitationRepository.save(invitation);
        auditService.record("ORG_INVITE_CREATED", "INVITATION", invitation.getId().toString(), Map.of("email", email));
        return toInvite(invitation);
    }

    @Transactional(readOnly = true)
    public List<TenancyDtos.InvitationResponse> invitations() {
        UserPrincipal user = authorizationService.requireUser();
        authorizationService.requireRole(AppUser.GlobalRole.OWNER, AppUser.GlobalRole.ADMIN);
        return invitationRepository.findByOrganizationIdOrderByCreatedAtDesc(user.getOrganizationId()).stream()
                .map(this::toInvite)
                .toList();
    }

    @Transactional
    public AppUser acceptInvitationInternal(
            String token, String displayName, String passwordHash) {
        OrganizationInvitation invitation = invitationRepository
                .findByToken(token)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Invitation not found"));
        if (invitation.getStatus() != OrganizationInvitation.Status.PENDING) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Invitation is not pending");
        }
        planLimitService.assertCanAddUser(invitation.getOrganizationId());
        if (userRepository.existsByEmailIgnoreCase(invitation.getEmail())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "User already exists");
        }
        AppUser user = new AppUser();
        user.setEmail(invitation.getEmail());
        user.setDisplayName(displayName == null || displayName.isBlank() ? invitation.getEmail() : displayName.trim());
        user.setPasswordHash(passwordHash);
        user.setGlobalRole(invitation.getRole());
        user.setOrganizationId(invitation.getOrganizationId());
        user = userRepository.save(user);
        invitation.setStatus(OrganizationInvitation.Status.ACCEPTED);
        invitation.setAcceptedAt(OffsetDateTime.now());
        invitationRepository.save(invitation);
        auditService.record("ORG_INVITE_ACCEPTED", "USER", user.getId().toString(), Map.of("email", user.getEmail()));
        return user;
    }

    private Organization requireOrg(UUID id) {
        return organizationRepository
                .findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Organization not found"));
    }

    private TenancyDtos.OrganizationResponse toOrg(Organization org) {
        return new TenancyDtos.OrganizationResponse(
                org.getId(), org.getName(), org.getSlug(), readMap(org.getSettingsJson()), org.getCreatedAt());
    }

    private TenancyDtos.InvitationResponse toInvite(OrganizationInvitation invitation) {
        return new TenancyDtos.InvitationResponse(
                invitation.getId(),
                invitation.getEmail(),
                invitation.getRole().name(),
                invitation.getStatus().name(),
                invitation.getToken(),
                invitation.getCreatedAt());
    }

    private Map<String, Object> readMap(String json) {
        try {
            if (json == null || json.isBlank()) {
                return Map.of();
            }
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception ex) {
            return Map.of();
        }
    }
}
