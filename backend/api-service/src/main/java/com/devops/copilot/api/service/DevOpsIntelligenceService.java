package com.devops.copilot.api.service;

import com.devops.copilot.api.dto.IntelligenceDtos;
import com.devops.copilot.domain.model.OperationApproval;
import com.devops.copilot.domain.repository.OperationApprovalRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Deterministic DevOps intelligence heuristics owned by Java.
 *
 * <p>These analyzers produce understandable findings/recommendations and can
 * open approval records for risky actions. They clearly label sample/evidence
 * modes and do not invent successful live MCP mutations.
 */
@Service
public class DevOpsIntelligenceService {

    private final OperationApprovalRepository approvalRepository;
    private final ObjectMapper objectMapper;

    public DevOpsIntelligenceService(
            OperationApprovalRepository approvalRepository, ObjectMapper objectMapper) {
        this.approvalRepository = approvalRepository;
        this.objectMapper = objectMapper;
    }

    public IntelligenceDtos.AnalysisResponse analyzePipeline(IntelligenceDtos.AnalysisRequest request) {
        String evidence = safe(request.rawEvidence()).toLowerCase(Locale.ROOT);
        List<String> findings = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();
        List<IntelligenceDtos.ProposedAction> actions = new ArrayList<>();

        if (evidence.contains("failed") || evidence.contains("error")) {
            findings.add("Pipeline evidence indicates a failed stage.");
            if (evidence.contains("configmap") || evidence.contains("secret")) {
                findings.add("Failure signature matches missing configuration/secret material.");
                recommendations.add("Compare ConfigMap/Secret keys with the previous healthy revision.");
            }
            if (evidence.contains("test")) {
                findings.add("Test stage appears implicated in the failure or slowdown.");
                recommendations.add("Isolate flaky tests and compare duration against baseline.");
            }
            recommendations.add("Re-run only the failed stage after validating prerequisites.");
        } else if (evidence.contains("slow") || evidence.contains("+3m") || evidence.contains("duration")) {
            findings.add("Pipeline completed but one or more stages are slower than baseline.");
            recommendations.add("Profile the slowest stage and check shared CI resource contention.");
        } else {
            findings.add("No hard failure markers found in provided pipeline evidence.");
            recommendations.add("Attach the failing stage log or build number for a deeper pass.");
        }

        String summary = "Pipeline analysis for "
                + (request.serviceName() == null ? "selected pipeline" : request.serviceName())
                + " in "
                + (request.environment() == null ? "unknown" : request.environment())
                + ".";

        return new IntelligenceDtos.AnalysisResponse(
                "PIPELINE",
                summary,
                findings,
                recommendations,
                actions,
                dataMode(request));
    }

    public IntelligenceDtos.AnalysisResponse analyzeKubernetes(IntelligenceDtos.AnalysisRequest request) {
        String evidence = safe(request.rawEvidence()).toLowerCase(Locale.ROOT);
        List<String> findings = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();
        List<IntelligenceDtos.ProposedAction> actions = new ArrayList<>();

        if (evidence.contains("crashloop") || evidence.contains("unhealthy") || evidence.contains("restarts")) {
            findings.add("Workload health signals show crash/restart pressure.");
            recommendations.add("Describe the unhealthy pods and inspect recent events/logs.");
            actions.add(new IntelligenceDtos.ProposedAction(
                    "restart_deployment",
                    "Restart the affected deployment after root-cause validation",
                    "HIGH",
                    true));
        }
        if (evidence.contains("memory") || evidence.contains("pressure") || evidence.contains("evict")) {
            findings.add("Node or pod memory pressure indicators are present.");
            recommendations.add("Consider temporary scale-out and review memory limits/retention.");
        }
        if (findings.isEmpty()) {
            findings.add("No critical Kubernetes failure markers found in the provided evidence.");
            recommendations.add("Provide pod status/events or connect live Kubernetes MCP discovery.");
        }

        return new IntelligenceDtos.AnalysisResponse(
                "KUBERNETES",
                "Kubernetes health analysis completed.",
                findings,
                recommendations,
                actions,
                dataMode(request));
    }

    public IntelligenceDtos.AnalysisResponse investigateLogs(IntelligenceDtos.AnalysisRequest request) {
        String evidence = safe(request.rawEvidence()).toLowerCase(Locale.ROOT);
        List<String> findings = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();

        if (evidence.contains("nullpointer") || evidence.contains("exception") || evidence.contains("error")) {
            findings.add("Error/exception patterns detected in log evidence.");
            recommendations.add("Pivot from first error timestamp to the preceding deploy/config change.");
        }
        if (evidence.contains("timeout") || evidence.contains("timed out")) {
            findings.add("Timeout patterns detected; dependency latency or deadlock is likely.");
            recommendations.add("Check downstream service SLOs and connection pool saturation.");
        }
        if (findings.isEmpty()) {
            findings.add("No high-severity error signatures found in the provided log excerpt.");
            recommendations.add("Widen the time window or include stack traces around the incident.");
        }

        return new IntelligenceDtos.AnalysisResponse(
                "LOGS",
                "Log investigation summary generated from provided evidence.",
                findings,
                recommendations,
                List.of(),
                dataMode(request));
    }

    @Transactional
    public IntelligenceDtos.AnalysisResponse investigateIncident(IntelligenceDtos.AnalysisRequest request) {
        String evidence = safe(request.rawEvidence()).toLowerCase(Locale.ROOT);
        List<String> findings = new ArrayList<>();
        List<String> recommendations = new ArrayList<>();
        List<IntelligenceDtos.ProposedAction> actions = new ArrayList<>();

        findings.add("Incident triage started for "
                + (request.serviceName() == null ? "affected service" : request.serviceName())
                + ".");

        if (evidence.contains("5xx") || evidence.contains("error rate") || evidence.contains("deploy")) {
            findings.add("Symptoms align with a recent deploy-related regression.");
            recommendations.add("Prepare a rollback candidate and validate config/secret completeness.");
            actions.add(new IntelligenceDtos.ProposedAction(
                    "rollback_deployment",
                    "Rollback the affected service to the previous healthy revision",
                    "CRITICAL",
                    true));
        }
        if (evidence.contains("latency") || evidence.contains("timeout")) {
            findings.add("Latency/timeout pressure is part of the incident signature.");
            recommendations.add("Inspect dependency health and saturation metrics.");
        }
        if (actions.isEmpty()) {
            recommendations.add("Collect deploy diff, pod events, and top error logs before mitigation.");
        }

        // Persist pending approvals for risky proposed actions (human-in-the-loop).
        for (IntelligenceDtos.ProposedAction action : actions) {
            OperationApproval approval = new OperationApproval();
            approval.setOperationName(action.operationName());
            approval.setDescription(action.description());
            approval.setRiskLevel(parseRisk(action.riskLevel()));
            approval.setStatus(OperationApproval.Status.PENDING);
            try {
                approval.setRequestJson(objectMapper.writeValueAsString(Map.of(
                        "serviceName", request.serviceName() == null ? "" : request.serviceName(),
                        "environment", request.environment() == null ? "" : request.environment(),
                        "evidence", safe(request.rawEvidence()))));
            } catch (Exception ex) {
                approval.setRequestJson("{}");
            }
            approvalRepository.save(approval);
        }

        return new IntelligenceDtos.AnalysisResponse(
                "INCIDENT",
                "Incident investigation completed with recommended next steps.",
                findings,
                recommendations,
                actions,
                dataMode(request));
    }

    private static String dataMode(IntelligenceDtos.AnalysisRequest request) {
        if (request == null || safe(request.rawEvidence()).isBlank()) {
            return "HEURISTIC_NO_EVIDENCE";
        }
        return "HEURISTIC_WITH_EVIDENCE";
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static OperationApproval.RiskLevel parseRisk(String value) {
        try {
            return OperationApproval.RiskLevel.valueOf(value.toUpperCase(Locale.ROOT));
        } catch (Exception ex) {
            return OperationApproval.RiskLevel.HIGH;
        }
    }
}
