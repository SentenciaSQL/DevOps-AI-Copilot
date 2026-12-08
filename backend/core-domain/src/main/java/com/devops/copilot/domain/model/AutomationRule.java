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
@Table(name = "automation_rules")
public class AutomationRule {

    public enum TriggerType {
        JENKINS_PIPELINE_FAILED,
        KUBERNETES_UNHEALTHY,
        INFRA_ALERT_THRESHOLD,
        MANUAL
    }

    public enum ActionType {
        FETCH_LOGS_AND_ANALYZE,
        INSPECT_PODS_AND_RECOMMEND,
        CREATE_INCIDENT_AND_NOTIFY,
        RUN_MCP_TOOL
    }

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false)
    private UUID organizationId;

    private UUID projectId;

    @Column(nullable = false)
    private String name;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private boolean enabled = true;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 80)
    private TriggerType triggerType;

    @Column(columnDefinition = "TEXT")
    private String triggerConditionJson;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 80)
    private ActionType actionType;

    @Column(columnDefinition = "TEXT")
    private String actionConfigJson;

    private UUID mcpServerId;
    private String mcpToolName;

    @Column(nullable = false)
    private boolean requireApproval = true;

    private UUID createdByUserId;

    @Column(nullable = false)
    private OffsetDateTime createdAt = OffsetDateTime.now();

    @Column(nullable = false)
    private OffsetDateTime updatedAt = OffsetDateTime.now();

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    public UUID getProjectId() { return projectId; }
    public void setProjectId(UUID projectId) { this.projectId = projectId; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public TriggerType getTriggerType() { return triggerType; }
    public void setTriggerType(TriggerType triggerType) { this.triggerType = triggerType; }
    public String getTriggerConditionJson() { return triggerConditionJson; }
    public void setTriggerConditionJson(String triggerConditionJson) { this.triggerConditionJson = triggerConditionJson; }
    public ActionType getActionType() { return actionType; }
    public void setActionType(ActionType actionType) { this.actionType = actionType; }
    public String getActionConfigJson() { return actionConfigJson; }
    public void setActionConfigJson(String actionConfigJson) { this.actionConfigJson = actionConfigJson; }
    public UUID getMcpServerId() { return mcpServerId; }
    public void setMcpServerId(UUID mcpServerId) { this.mcpServerId = mcpServerId; }
    public String getMcpToolName() { return mcpToolName; }
    public void setMcpToolName(String mcpToolName) { this.mcpToolName = mcpToolName; }
    public boolean isRequireApproval() { return requireApproval; }
    public void setRequireApproval(boolean requireApproval) { this.requireApproval = requireApproval; }
    public UUID getCreatedByUserId() { return createdByUserId; }
    public void setCreatedByUserId(UUID createdByUserId) { this.createdByUserId = createdByUserId; }
    public OffsetDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(OffsetDateTime createdAt) { this.createdAt = createdAt; }
    public OffsetDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(OffsetDateTime updatedAt) { this.updatedAt = updatedAt; }
}
