package com.devops.copilot.security;

import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

public class UserPrincipal implements UserDetails {

    private final UUID id;
    private final String email;
    private final String displayName;
    private final String role;
    private final UUID organizationId;
    private final String passwordHash;
    private final boolean enabled;

    public UserPrincipal(
            UUID id,
            String email,
            String displayName,
            String role,
            UUID organizationId,
            String passwordHash,
            boolean enabled) {
        this.id = id;
        this.email = email;
        this.displayName = displayName;
        this.role = role;
        this.organizationId = organizationId;
        this.passwordHash = passwordHash;
        this.enabled = enabled;
    }

    public UUID getId() { return id; }
    public String getDisplayName() { return displayName; }
    public String getRole() { return role; }
    public UUID getOrganizationId() { return organizationId; }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority("ROLE_" + role));
    }

    @Override
    public String getPassword() { return passwordHash; }

    @Override
    public String getUsername() { return email; }

    @Override
    public boolean isAccountNonExpired() { return true; }

    @Override
    public boolean isAccountNonLocked() { return true; }

    @Override
    public boolean isCredentialsNonExpired() { return true; }

    @Override
    public boolean isEnabled() { return enabled; }
}
