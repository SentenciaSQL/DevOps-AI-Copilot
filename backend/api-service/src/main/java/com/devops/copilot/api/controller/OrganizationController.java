package com.devops.copilot.api.controller;

import com.devops.copilot.api.dto.AuthDtos;
import com.devops.copilot.api.dto.TenancyDtos;
import com.devops.copilot.api.service.OrganizationAdminService;
import com.devops.copilot.domain.model.AppUser;
import com.devops.copilot.domain.repository.OrganizationRepository;
import com.devops.copilot.security.JwtService;
import java.util.List;
import java.util.Map;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/organization")
public class OrganizationController {

    private final OrganizationAdminService organizationAdminService;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final OrganizationRepository organizationRepository;

    public OrganizationController(
            OrganizationAdminService organizationAdminService,
            PasswordEncoder passwordEncoder,
            JwtService jwtService,
            OrganizationRepository organizationRepository) {
        this.organizationAdminService = organizationAdminService;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.organizationRepository = organizationRepository;
    }

    @GetMapping
    public TenancyDtos.OrganizationResponse current() {
        return organizationAdminService.currentOrg();
    }

    @PutMapping
    public TenancyDtos.OrganizationResponse update(@RequestBody TenancyDtos.UpdateOrganizationRequest request) {
        return organizationAdminService.update(request);
    }

    @GetMapping("/members")
    public List<TenancyDtos.MemberResponse> members() {
        return organizationAdminService.members();
    }

    @GetMapping("/invitations")
    public List<TenancyDtos.InvitationResponse> invitations() {
        return organizationAdminService.invitations();
    }

    @PostMapping("/invitations")
    public TenancyDtos.InvitationResponse invite(@RequestBody TenancyDtos.InviteRequest request) {
        return organizationAdminService.invite(request);
    }

    @PostMapping("/invitations/accept")
    public AuthDtos.AuthResponse acceptInvite(@RequestBody Map<String, String> body) {
        String token = body.get("token");
        String displayName = body.get("displayName");
        String password = body.get("password");
        if (password == null || password.length() < 8) {
            throw new org.springframework.web.server.ResponseStatusException(
                    org.springframework.http.HttpStatus.BAD_REQUEST, "password must be 8+ characters");
        }
        AppUser user = organizationAdminService.acceptInvitationInternal(
                token, displayName, passwordEncoder.encode(password));
        String orgName = organizationRepository
                .findById(user.getOrganizationId())
                .map(org -> org.getName())
                .orElse(null);
        String access = jwtService.issueToken(
                user.getId(), user.getEmail(), user.getGlobalRole().name(), user.getOrganizationId());
        return new AuthDtos.AuthResponse(
                access,
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getGlobalRole().name(),
                user.getOrganizationId(),
                orgName);
    }
}
