package com.devops.copilot.api.dto;

import java.util.UUID;

public final class AuthDtos {
    private AuthDtos() {}

    public record LoginRequest(String email, String password) {}

    public record RegisterRequest(
            String email,
            String password,
            String displayName,
            String organizationName) {}

    public record AuthResponse(
            String accessToken,
            UUID userId,
            String email,
            String displayName,
            String role,
            UUID organizationId,
            String organizationName) {}

    public record MeResponse(
            UUID userId,
            String email,
            String displayName,
            String role,
            UUID organizationId) {}
}
