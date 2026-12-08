package com.devops.copilot.api.service;

import com.devops.copilot.domain.model.AppUser;
import com.devops.copilot.domain.model.ProjectMembership;
import com.devops.copilot.domain.repository.ProjectMembershipRepository;
import com.devops.copilot.security.UserPrincipal;
import java.util.EnumSet;
import java.util.Set;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

@Service
public class AuthorizationService {

    private final ProjectMembershipRepository membershipRepository;

    public AuthorizationService(ProjectMembershipRepository membershipRepository) {
        this.membershipRepository = membershipRepository;
    }

    public UserPrincipal requireUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !(auth.getPrincipal() instanceof UserPrincipal principal)) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Authentication required");
        }
        return principal;
    }

    public void requireRole(AppUser.GlobalRole... allowed) {
        UserPrincipal user = requireUser();
        Set<AppUser.GlobalRole> set = EnumSet.noneOf(AppUser.GlobalRole.class);
        for (AppUser.GlobalRole role : allowed) {
            set.add(role);
        }
        AppUser.GlobalRole current;
        try {
            current = AppUser.GlobalRole.valueOf(user.getRole());
        } catch (Exception ex) {
            current = AppUser.GlobalRole.VIEWER;
        }
        if (!set.contains(current) && current != AppUser.GlobalRole.OWNER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Insufficient role: " + user.getRole());
        }
    }

    public void requireProjectAccess(UUID projectId, ProjectMembership.Role minimum) {
        if (projectId == null) {
            return;
        }
        UserPrincipal user = requireUser();
        if ("OWNER".equals(user.getRole()) || "ADMIN".equals(user.getRole())) {
            return;
        }
        ProjectMembership membership = membershipRepository
                .findByProjectIdAndUserId(projectId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "No project membership"));
        if (rank(membership.getRole()) < rank(minimum)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Project role too low");
        }
    }

    private static int rank(ProjectMembership.Role role) {
        return switch (role) {
            case VIEWER -> 1;
            case OPERATOR -> 2;
            case ADMIN -> 3;
            case OWNER -> 4;
        };
    }
}
