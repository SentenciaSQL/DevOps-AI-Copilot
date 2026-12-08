package com.devops.copilot.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.util.UUID;
import org.springframework.http.HttpHeaders;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final InternalTokenProperties internalTokenProperties;

    public JwtAuthenticationFilter(JwtService jwtService, InternalTokenProperties internalTokenProperties) {
        this.jwtService = jwtService;
        this.internalTokenProperties = internalTokenProperties;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        String header = request.getHeader(HttpHeaders.AUTHORIZATION);
        String internal = request.getHeader("X-Internal-Token");
        String queryToken = request.getParameter("access_token");
        String bearer = null;
        if (header != null && header.startsWith("Bearer ")) {
            bearer = header.substring(7);
        } else if (queryToken != null && !queryToken.isBlank()) {
            // EventSource cannot set Authorization headers; allow token query for SSE only.
            bearer = queryToken;
        }

        if (bearer != null) {
            try {
                Claims claims = jwtService.parse(bearer);
                String orgClaim = String.valueOf(claims.getOrDefault("organizationId", ""));
                UUID orgId = orgClaim == null || orgClaim.isBlank() ? null : UUID.fromString(orgClaim);
                UserPrincipal principal = new UserPrincipal(
                        UUID.fromString(claims.getSubject()),
                        String.valueOf(claims.get("email")),
                        String.valueOf(claims.getOrDefault("email", "user")),
                        String.valueOf(claims.getOrDefault("role", "VIEWER")),
                        orgId,
                        "N/A",
                        true);
                UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                        principal, null, principal.getAuthorities());
                auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                SecurityContextHolder.getContext().setAuthentication(auth);
            } catch (Exception ignored) {
                SecurityContextHolder.clearContext();
            }
        } else if (internal != null
                && !internal.isBlank()
                && internal.equals(internalTokenProperties.getToken())) {
            // Service-to-service calls from Python AI service (configured shared token).
            UserPrincipal principal = new UserPrincipal(
                    UUID.fromString("00000000-0000-0000-0000-000000000001"),
                    "ai-service@internal",
                    "AI Service",
                    "OPERATOR",
                    null,
                    "N/A",
                    true);
            UsernamePasswordAuthenticationToken auth = new UsernamePasswordAuthenticationToken(
                    principal, null, principal.getAuthorities());
            SecurityContextHolder.getContext().setAuthentication(auth);
        }

        filterChain.doFilter(request, response);
    }
}
