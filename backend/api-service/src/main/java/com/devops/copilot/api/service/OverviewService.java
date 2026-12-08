package com.devops.copilot.api.service;

import com.devops.copilot.api.dto.OverviewResponse;
import com.devops.copilot.domain.model.McpServer;
import com.devops.copilot.domain.model.OperationApproval;
import com.devops.copilot.domain.repository.AiExecutionRepository;
import com.devops.copilot.domain.repository.InvestigationRepository;
import com.devops.copilot.domain.repository.McpServerRepository;
import com.devops.copilot.domain.repository.OperationApprovalRepository;
import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OverviewService {

    private final McpServerRepository mcpServerRepository;
    private final AiExecutionRepository aiExecutionRepository;
    private final OperationApprovalRepository approvalRepository;
    private final InvestigationRepository investigationRepository;
    private final AuthorizationService authorizationService;

    public OverviewService(
            McpServerRepository mcpServerRepository,
            AiExecutionRepository aiExecutionRepository,
            OperationApprovalRepository approvalRepository,
            InvestigationRepository investigationRepository,
            AuthorizationService authorizationService) {
        this.mcpServerRepository = mcpServerRepository;
        this.aiExecutionRepository = aiExecutionRepository;
        this.approvalRepository = approvalRepository;
        this.investigationRepository = investigationRepository;
        this.authorizationService = authorizationService;
    }

    @Transactional(readOnly = true)
    public OverviewResponse getOverview() {
        authorizationService.requireUser();

        long servers = mcpServerRepository.count();
        long connected = mcpServerRepository.findAll().stream()
                .filter(server -> server.getStatus() == McpServer.ConnectionStatus.CONNECTED)
                .count();
        long aiCount = aiExecutionRepository.count();
        int pendingApprovals = approvalRepository
                .findByStatusOrderByCreatedAtDesc(OperationApproval.Status.PENDING)
                .size();
        long investigations = investigationRepository.count();

        String availability = servers == 0
                ? "n/a"
                : String.format("%.1f%%", (connected * 100.0) / servers);

        List<String> insights = new ArrayList<>();
        insights.add(connected + " of " + servers + " MCP servers currently CONNECTED.");
        insights.add(aiCount + " AI executions recorded.");
        insights.add(pendingApprovals + " approvals pending human review.");
        insights.add(investigations + " RCA investigations stored.");
        if (servers > 0 && connected == 0) {
            insights.add("No live MCP connections — inventory cards may still use local mock data.");
        }

        return new OverviewResponse(
                availability,
                (int) Math.min(aiCount, Integer.MAX_VALUE),
                servers == 0 ? "0%" : String.format("%.0f%%", (connected * 100.0) / Math.max(servers, 1)),
                pendingApprovals,
                insights);
    }
}
