package com.devops.copilot.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "mcp_servers")
public class McpServer {

    public enum Kind {
        GITHUB,
        JENKINS,
        KUBERNETES,
        CUSTOM
    }

    public enum TransportType {
        STREAMABLE_HTTP,
        STDIO
    }

    public enum ConnectionStatus {
        CONNECTED,
        WARNING,
        DISCONNECTED,
        ERROR
    }

    @Id
    @GeneratedValue
    private UUID id;

    private UUID organizationId;
    private UUID projectId;

    @Column(nullable = false)
    private String name;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private Kind kind;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private TransportType transportType;

    @Column(nullable = false, length = 1024)
    private String endpointOrCommand;

    @Column(nullable = false)
    private boolean enabled = true;

    @Column(nullable = false)
    private boolean allowlisted = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private ConnectionStatus status = ConnectionStatus.DISCONNECTED;

    @Column(length = 2000)
    private String lastError;

    @Column(columnDefinition = "TEXT")
    private String credentialsEncrypted;

    private Integer maxExecutionsPerMinute = 30;

    @Column(nullable = false)
    private boolean readOnlyDefault = true;

    private OffsetDateTime lastCheckedAt;

    private OffsetDateTime createdAt = OffsetDateTime.now();

    private OffsetDateTime updatedAt = OffsetDateTime.now();

    public UUID getId() {
        return id;
    }

    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    public UUID getProjectId() { return projectId; }
    public void setProjectId(UUID projectId) { this.projectId = projectId; }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public Kind getKind() {
        return kind;
    }

    public void setKind(Kind kind) {
        this.kind = kind;
    }

    public TransportType getTransportType() {
        return transportType;
    }

    public void setTransportType(TransportType transportType) {
        this.transportType = transportType;
    }

    public String getEndpointOrCommand() {
        return endpointOrCommand;
    }

    public void setEndpointOrCommand(String endpointOrCommand) {
        this.endpointOrCommand = endpointOrCommand;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public boolean isAllowlisted() {
        return allowlisted;
    }

    public void setAllowlisted(boolean allowlisted) {
        this.allowlisted = allowlisted;
    }

    public ConnectionStatus getStatus() {
        return status;
    }

    public void setStatus(ConnectionStatus status) {
        this.status = status;
    }

    public String getLastError() {
        return lastError;
    }

    public void setLastError(String lastError) {
        this.lastError = lastError;
    }

    public String getCredentialsEncrypted() { return credentialsEncrypted; }
    public void setCredentialsEncrypted(String credentialsEncrypted) { this.credentialsEncrypted = credentialsEncrypted; }
    public Integer getMaxExecutionsPerMinute() { return maxExecutionsPerMinute; }
    public void setMaxExecutionsPerMinute(Integer maxExecutionsPerMinute) { this.maxExecutionsPerMinute = maxExecutionsPerMinute; }
    public boolean isReadOnlyDefault() { return readOnlyDefault; }
    public void setReadOnlyDefault(boolean readOnlyDefault) { this.readOnlyDefault = readOnlyDefault; }

    public OffsetDateTime getLastCheckedAt() {
        return lastCheckedAt;
    }

    public void setLastCheckedAt(OffsetDateTime lastCheckedAt) {
        this.lastCheckedAt = lastCheckedAt;
    }

    public OffsetDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(OffsetDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public OffsetDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(OffsetDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
