package com.devops.copilot.api.config;

import com.devops.copilot.domain.model.AutomationTemplate;
import com.devops.copilot.domain.repository.AutomationTemplateRepository;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

@Component
public class AutomationTemplateSeeder implements ApplicationRunner {

    private final AutomationTemplateRepository repository;

    public AutomationTemplateSeeder(AutomationTemplateRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(ApplicationArguments args) {
        seed("jenkins-failed-analyze", "Failed Jenkins pipeline analyzer",
                "When a Jenkins pipeline fails, fetch logs and open an analysis path.",
                "CI_CD", "JENKINS_PIPELINE_FAILED", "FETCH_LOGS_AND_ANALYZE", true, 10);
        seed("k8s-unhealthy-inspect", "Unhealthy Kubernetes workload inspector",
                "On unhealthy pod signals, inspect pods and recommend next steps (no auto-remediation).",
                "INFRASTRUCTURE", "KUBERNETES_UNHEALTHY", "INSPECT_PODS_AND_RECOMMEND", true, 20);
        seed("infra-alert-incident", "Infra alert to incident",
                "Convert threshold alerts into an incident notification workflow.",
                "OPERATIONS", "INFRA_ALERT_THRESHOLD", "CREATE_INCIDENT_AND_NOTIFY", true, 30);
        seed("manual-mcp-read", "Manual MCP read tool",
                "Operator-triggered MCP tool run. Mutating tools still require approval.",
                "MCP", "MANUAL", "RUN_MCP_TOOL", true, 40);
    }

    private void seed(
            String code,
            String name,
            String description,
            String category,
            String trigger,
            String action,
            boolean approval,
            int sort) {
        if (repository.findByCodeIgnoreCase(code).isPresent()) {
            return;
        }
        AutomationTemplate template = new AutomationTemplate();
        template.setCode(code);
        template.setName(name);
        template.setDescription(description);
        template.setCategory(category);
        template.setTriggerType(trigger);
        template.setActionType(action);
        template.setTriggerConditionJson("{\"source\":\"template\"}");
        template.setActionConfigJson("{\"templateCode\":\"" + code + "\"}");
        template.setRequireApproval(approval);
        template.setSortOrder(sort);
        template.setActive(true);
        repository.save(template);
    }
}
