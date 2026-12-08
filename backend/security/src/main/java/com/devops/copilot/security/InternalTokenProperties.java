package com.devops.copilot.security;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "devops.security.internal")
public class InternalTokenProperties {

    /** Shared secret for Java ↔ Python service calls. */
    private String token = "dev-internal-token-change-me";

    public String getToken() { return token; }
    public void setToken(String token) { this.token = token; }
}
