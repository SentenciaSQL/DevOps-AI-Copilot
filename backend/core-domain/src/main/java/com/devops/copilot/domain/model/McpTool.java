package com.devops.copilot.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "mcp_tools")
public class McpTool {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false)
    private UUID mcpServerId;

    @Column(nullable = false)
    private String toolName;

    @Column(length = 2000)
    private String description;

    @Column(nullable = false)
    private boolean readOnly = true;

    @Column(length = 4000)
    private String inputSchemaJson;

    private OffsetDateTime discoveredAt = OffsetDateTime.now();

    public UUID getId() {
        return id;
    }

    public UUID getMcpServerId() {
        return mcpServerId;
    }

    public void setMcpServerId(UUID mcpServerId) {
        this.mcpServerId = mcpServerId;
    }

    public String getToolName() {
        return toolName;
    }

    public void setToolName(String toolName) {
        this.toolName = toolName;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isReadOnly() {
        return readOnly;
    }

    public void setReadOnly(boolean readOnly) {
        this.readOnly = readOnly;
    }

    public String getInputSchemaJson() {
        return inputSchemaJson;
    }

    public void setInputSchemaJson(String inputSchemaJson) {
        this.inputSchemaJson = inputSchemaJson;
    }

    public OffsetDateTime getDiscoveredAt() {
        return discoveredAt;
    }

    public void setDiscoveredAt(OffsetDateTime discoveredAt) {
        this.discoveredAt = discoveredAt;
    }
}
