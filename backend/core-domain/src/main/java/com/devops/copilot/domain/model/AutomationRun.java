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
@Table(name = "automation_runs")
public class AutomationRun {

    public enum Status {
        STARTED,
        AWAITING_APPROVAL,
        COMPLETED,
        FAILED,
        SKIPPED
    }

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false)
    private UUID organizationId;

    @Column(nullable = false)
    private UUID automationRuleId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40)
    private Status status = Status.STARTED;

    @Column(columnDefinition = "TEXT")
    private String triggerPayloadJson;

    @Column(columnDefinition = "TEXT")
    private String resultSummary;

    private UUID approvalId;

    @Column(columnDefinition = "TEXT")
    private String errorMessage;

    @Column(nullable = false)
    private OffsetDateTime startedAt = OffsetDateTime.now();

    private OffsetDateTime finishedAt;

    public UUID getId() { return id; }
    public UUID getOrganizationId() { return organizationId; }
    public void setOrganizationId(UUID organizationId) { this.organizationId = organizationId; }
    public UUID getAutomationRuleId() { return automationRuleId; }
    public void setAutomationRuleId(UUID automationRuleId) { this.automationRuleId = automationRuleId; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
    public String getTriggerPayloadJson() { return triggerPayloadJson; }
    public void setTriggerPayloadJson(String triggerPayloadJson) { this.triggerPayloadJson = triggerPayloadJson; }
    public String getResultSummary() { return resultSummary; }
    public void setResultSummary(String resultSummary) { this.resultSummary = resultSummary; }
    public UUID getApprovalId() { return approvalId; }
    public void setApprovalId(UUID approvalId) { this.approvalId = approvalId; }
    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }
    public OffsetDateTime getStartedAt() { return startedAt; }
    public void setStartedAt(OffsetDateTime startedAt) { this.startedAt = startedAt; }
    public OffsetDateTime getFinishedAt() { return finishedAt; }
    public void setFinishedAt(OffsetDateTime finishedAt) { this.finishedAt = finishedAt; }
}
