package com.devops.copilot.api.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "devops.ai.queue")
public class AiQueueProperties {
    /** local = in-process executor; redis = shared queue for horizontal scale. */
    private String mode = "local";
    private String key = "devops:ai:jobs";

    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }
    public String getKey() { return key; }
    public void setKey(String key) { this.key = key; }

    public boolean useRedis() {
        return "redis".equalsIgnoreCase(mode);
    }
}
