package com.devops.copilot.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "devops.security.jwt")
public class JwtProperties {

    private String secret = "devops-ai-copilot-dev-secret-change-me-32bytes-min";
    private long expirationMinutes = 720;
    private String issuer = "devops-ai-copilot";

    public String getSecret() { return secret; }
    public void setSecret(String secret) { this.secret = secret; }
    public long getExpirationMinutes() { return expirationMinutes; }
    public void setExpirationMinutes(long expirationMinutes) { this.expirationMinutes = expirationMinutes; }
    public String getIssuer() { return issuer; }
    public void setIssuer(String issuer) { this.issuer = issuer; }
}
