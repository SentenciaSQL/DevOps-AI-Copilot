package com.devops.copilot.domain.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "subscription_plans")
public class SubscriptionPlan {

    @Id
    @GeneratedValue
    private UUID id;

    @Column(nullable = false, unique = true, length = 40)
    private String code;

    @Column(nullable = false, length = 120)
    private String displayName;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false)
    private int maxUsers;

    @Column(nullable = false)
    private int maxProjects;

    @Column(nullable = false)
    private int maxMcpConnections;

    @Column(nullable = false)
    private int maxAiExecutionsMonthly;

    @Column(nullable = false)
    private int maxAutomations;

    private String stripePriceId;

    @Column(nullable = false)
    private boolean active = true;

    @Column(nullable = false)
    private int sortOrder = 0;

    public UUID getId() { return id; }
    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
    public String getDisplayName() { return displayName; }
    public void setDisplayName(String displayName) { this.displayName = displayName; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public int getMaxUsers() { return maxUsers; }
    public void setMaxUsers(int maxUsers) { this.maxUsers = maxUsers; }
    public int getMaxProjects() { return maxProjects; }
    public void setMaxProjects(int maxProjects) { this.maxProjects = maxProjects; }
    public int getMaxMcpConnections() { return maxMcpConnections; }
    public void setMaxMcpConnections(int maxMcpConnections) { this.maxMcpConnections = maxMcpConnections; }
    public int getMaxAiExecutionsMonthly() { return maxAiExecutionsMonthly; }
    public void setMaxAiExecutionsMonthly(int maxAiExecutionsMonthly) { this.maxAiExecutionsMonthly = maxAiExecutionsMonthly; }
    public int getMaxAutomations() { return maxAutomations; }
    public void setMaxAutomations(int maxAutomations) { this.maxAutomations = maxAutomations; }
    public String getStripePriceId() { return stripePriceId; }
    public void setStripePriceId(String stripePriceId) { this.stripePriceId = stripePriceId; }
    public boolean isActive() { return active; }
    public void setActive(boolean active) { this.active = active; }
    public int getSortOrder() { return sortOrder; }
    public void setSortOrder(int sortOrder) { this.sortOrder = sortOrder; }
}
