package com.devops.copilot.api.dto;

import java.util.List;

public record OverviewResponse(
        String infrastructureHealth,
        int activeDeployments,
        String pipelineSuccessRate,
        int openIncidents,
        List<String> recentAiActivity) {}
