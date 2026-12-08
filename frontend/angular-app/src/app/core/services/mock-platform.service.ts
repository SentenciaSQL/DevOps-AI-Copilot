import { Injectable, signal } from '@angular/core';
import {
  ActivityItem,
  AiExecutionRecord,
  DeploymentSummary,
  Incident,
  K8sCluster,
  MetricCard,
  McpIntegration,
  PipelineRun,
} from '../models/platform.models';

/**
 * Phase 2 mock data service.
 * Clearly simulated until real backend/MCP integrations land in later phases.
 */
@Injectable({ providedIn: 'root' })
export class MockPlatformService {
  readonly metrics = signal<MetricCard[]>([
    { title: 'Infrastructure Health', value: '98.4%', delta: '+0.6% this week', tone: 'ok' },
    { title: 'Active Deployments', value: '12', delta: '2 in progress', tone: 'warn' },
    { title: 'Pipeline Success Rate', value: '94.1%', delta: '+1.9% this week', tone: 'ok' },
    { title: 'Open Incidents', value: '3', delta: '1 high severity', tone: 'danger' },
  ]);

  readonly activities = signal<ActivityItem[]>([
    {
      id: 'a1',
      title: 'Deployment failure analysis',
      summary: 'AI identified a missing ConfigMap key in checkout-api release 1.8.4.',
      time: '2m ago',
      category: 'ai',
    },
    {
      id: 'a2',
      title: 'Kubernetes health scan',
      summary: '2 pods restarting in payments namespace; memory pressure likely.',
      time: '14m ago',
      category: 'infra',
    },
    {
      id: 'a3',
      title: 'Jenkins pipeline review',
      summary: 'payments-ci #1842 slowed by integration tests (+3m).',
      time: '38m ago',
      category: 'pipeline',
    },
    {
      id: 'a4',
      title: 'Incident triage assist',
      summary: 'Recommended rollback for checkout-api after elevated 5xx rate.',
      time: '1h ago',
      category: 'incident',
    },
  ]);

  readonly deployments = signal<DeploymentSummary[]>([
    {
      id: 'd1',
      service: 'checkout-api',
      version: '1.8.4',
      environment: 'Production',
      status: 'degraded',
      updatedAt: '8m ago',
    },
    {
      id: 'd2',
      service: 'payments-worker',
      version: '2.3.1',
      environment: 'Production',
      status: 'healthy',
      updatedAt: '26m ago',
    },
    {
      id: 'd3',
      service: 'auth-gateway',
      version: '4.1.0',
      environment: 'Staging',
      status: 'healthy',
      updatedAt: '1h ago',
    },
    {
      id: 'd4',
      service: 'billing-ui',
      version: '0.9.7',
      environment: 'Development',
      status: 'healthy',
      updatedAt: '2h ago',
    },
  ]);

  readonly pipelineSuccessSeries = signal<number[]>([88, 90, 91, 89, 93, 94, 94]);
  readonly incidentTrendSeries = signal<number[]>([5, 4, 6, 3, 4, 2, 3]);

  readonly cluster = signal<K8sCluster>({
    id: 'c1',
    name: 'payments-prod-eks',
    provider: 'AWS EKS',
    region: 'eu-west-1',
    version: '1.31',
    status: 'degraded',
    namespaces: ['payments', 'checkout', 'platform', 'monitoring'],
    nodes: [
      {
        name: 'ip-10-0-12-21',
        status: 'healthy',
        roles: 'worker',
        version: 'v1.31.2',
        cpu: '62%',
        memory: '71%',
      },
      {
        name: 'ip-10-0-14-8',
        status: 'degraded',
        roles: 'worker',
        version: 'v1.31.2',
        cpu: '84%',
        memory: '89%',
      },
      {
        name: 'ip-10-0-8-44',
        status: 'healthy',
        roles: 'worker',
        version: 'v1.31.2',
        cpu: '41%',
        memory: '55%',
      },
    ],
    pods: [
      {
        name: 'checkout-api-7d8f9c',
        namespace: 'checkout',
        status: 'critical',
        restarts: 7,
        cpu: '120m',
        memory: '410Mi',
        node: 'ip-10-0-14-8',
        age: '46m',
      },
      {
        name: 'checkout-api-6ab21e',
        namespace: 'checkout',
        status: 'healthy',
        restarts: 0,
        cpu: '90m',
        memory: '320Mi',
        node: 'ip-10-0-12-21',
        age: '2h',
      },
      {
        name: 'payments-worker-9f2aa1',
        namespace: 'payments',
        status: 'healthy',
        restarts: 1,
        cpu: '210m',
        memory: '512Mi',
        node: 'ip-10-0-8-44',
        age: '5h',
      },
      {
        name: 'auth-gateway-3cc01b',
        namespace: 'platform',
        status: 'healthy',
        restarts: 0,
        cpu: '70m',
        memory: '256Mi',
        node: 'ip-10-0-12-21',
        age: '1d',
      },
      {
        name: 'prometheus-0',
        namespace: 'monitoring',
        status: 'degraded',
        restarts: 2,
        cpu: '350m',
        memory: '1.2Gi',
        node: 'ip-10-0-14-8',
        age: '3d',
      },
    ],
    deployments: [
      {
        name: 'checkout-api',
        namespace: 'checkout',
        ready: '1/2',
        upToDate: 2,
        available: 1,
        status: 'critical',
      },
      {
        name: 'payments-worker',
        namespace: 'payments',
        ready: '3/3',
        upToDate: 3,
        available: 3,
        status: 'healthy',
      },
      {
        name: 'auth-gateway',
        namespace: 'platform',
        ready: '2/2',
        upToDate: 2,
        available: 2,
        status: 'healthy',
      },
    ],
    services: [
      {
        name: 'checkout-api',
        namespace: 'checkout',
        type: 'ClusterIP',
        clusterIp: '10.100.12.8',
        ports: '8080/TCP',
      },
      {
        name: 'payments-worker',
        namespace: 'payments',
        type: 'ClusterIP',
        clusterIp: '10.100.20.14',
        ports: '9090/TCP',
      },
      {
        name: 'auth-gateway',
        namespace: 'platform',
        type: 'LoadBalancer',
        clusterIp: '10.100.1.5',
        ports: '443:31200/TCP',
      },
    ],
  });

  readonly pipelines = signal<PipelineRun[]>([
    {
      id: 'p1',
      name: 'payments-ci',
      repository: 'acme/payments-platform',
      branch: 'main',
      buildNumber: 1842,
      status: 'success',
      duration: '8m 12s',
      lastExecution: '26m ago',
      environment: 'Production',
      stages: [
        { name: 'Checkout', status: 'success', duration: '12s' },
        { name: 'Build', status: 'success', duration: '2m 40s' },
        { name: 'Unit Tests', status: 'success', duration: '1m 55s' },
        { name: 'Integration Tests', status: 'success', duration: '3m 05s' },
        { name: 'Deploy', status: 'success', duration: '20s' },
      ],
      logs: `[INFO] Starting pipeline payments-ci #1842
[INFO] Checkout completed
[INFO] Build completed in 2m 40s
[INFO] Unit tests: 412 passed
[WARN] Integration suite took +3m vs baseline
[INFO] Deployed payments-worker:2.3.1 to Production
[INFO] Pipeline finished successfully`,
    },
    {
      id: 'p2',
      name: 'checkout-deploy',
      repository: 'acme/checkout-api',
      branch: 'release/1.8.4',
      buildNumber: 391,
      status: 'failed',
      duration: '4m 48s',
      lastExecution: '12m ago',
      environment: 'Production',
      stages: [
        { name: 'Checkout', status: 'success', duration: '9s' },
        { name: 'Build', status: 'success', duration: '1m 50s' },
        { name: 'Smoke Tests', status: 'success', duration: '45s' },
        { name: 'Deploy', status: 'failed', duration: '1m 12s' },
        { name: 'Verify', status: 'cancelled', duration: '-' },
      ],
      logs: `[INFO] Starting pipeline checkout-deploy #391
[INFO] Image built: checkout-api:1.8.4
[INFO] Smoke tests passed
[ERROR] Deploy failed: ConfigMap checkout-config missing key STRIPE_WEBHOOK_SECRET
[ERROR] Rollout aborted. Previous revision still serving traffic.
[INFO] Pipeline failed`,
    },
    {
      id: 'p3',
      name: 'auth-gateway-ci',
      repository: 'acme/auth-gateway',
      branch: 'develop',
      buildNumber: 902,
      status: 'running',
      duration: '3m 10s',
      lastExecution: 'now',
      environment: 'Staging',
      stages: [
        { name: 'Checkout', status: 'success', duration: '8s' },
        { name: 'Build', status: 'success', duration: '1m 20s' },
        { name: 'Tests', status: 'running', duration: '1m 42s' },
        { name: 'Package', status: 'queued', duration: '-' },
      ],
      logs: `[INFO] Starting pipeline auth-gateway-ci #902
[INFO] Checkout completed
[INFO] Build completed
[INFO] Running unit tests...`,
    },
  ]);

  readonly incidents = signal<Incident[]>([
    {
      id: 'i1',
      title: 'Elevated 5xx on checkout-api',
      severity: 'high',
      affectedService: 'checkout-api',
      status: 'investigating',
      detectedAt: '18m ago',
      possibleRootCause: 'Missing ConfigMap key after release 1.8.4',
      aiSummary:
        'Error rate rose from 0.4% to 7.8% immediately after deploy. Pods crash-loop when webhook secret is absent.',
      recommendedActions: [
        'Rollback checkout-api to 1.8.3',
        'Restore STRIPE_WEBHOOK_SECRET in checkout-config',
        'Re-run canary deploy after secret validation',
      ],
    },
    {
      id: 'i2',
      title: 'Node memory pressure in prod cluster',
      severity: 'medium',
      affectedService: 'payments-prod-eks',
      status: 'open',
      detectedAt: '42m ago',
      possibleRootCause: 'Prometheus retention + checkout restart storm',
      aiSummary:
        'Node ip-10-0-14-8 is at 89% memory. Eviction risk for non-critical pods in monitoring namespace.',
      recommendedActions: [
        'Scale node group by +1',
        'Reduce Prometheus retention temporarily',
        'Investigate checkout CrashLoopBackOff',
      ],
    },
    {
      id: 'i3',
      title: 'Slow Jenkins integration stage',
      severity: 'low',
      affectedService: 'payments-ci',
      status: 'mitigated',
      detectedAt: '3h ago',
      possibleRootCause: 'Flaky shared test database pool',
      aiSummary: 'Integration stage averaged +3 minutes. Flakes concentrated in order-flow suite.',
      recommendedActions: [
        'Isolate test DB pool for CI',
        'Quarantine flaky order-flow cases',
      ],
    },
  ]);

  readonly integrations = signal<McpIntegration[]>([
    {
      id: 'mcp-github',
      name: 'GitHub MCP',
      kind: 'GitHub',
      transport: 'STREAMABLE_HTTP',
      endpoint: 'https://mcp.github.internal/v1',
      status: 'connected',
      enabled: true,
      lastCheckedAt: '1m ago',
      tools: [
        { name: 'list_pull_requests', description: 'List repository pull requests', readOnly: true },
        { name: 'get_workflow_run', description: 'Inspect GitHub Actions workflow run', readOnly: true },
        { name: 'create_issue', description: 'Create a GitHub issue', readOnly: false },
      ],
    },
    {
      id: 'mcp-jenkins',
      name: 'Jenkins MCP',
      kind: 'Jenkins',
      transport: 'STREAMABLE_HTTP',
      endpoint: 'https://jenkins.acme.internal/mcp',
      status: 'connected',
      enabled: true,
      lastCheckedAt: '3m ago',
      tools: [
        { name: 'list_jobs', description: 'List Jenkins jobs', readOnly: true },
        { name: 'get_build', description: 'Fetch build details and status', readOnly: true },
        { name: 'trigger_build', description: 'Trigger a Jenkins job', readOnly: false },
      ],
    },
    {
      id: 'mcp-k8s',
      name: 'Kubernetes MCP',
      kind: 'Kubernetes',
      transport: 'STDIO',
      endpoint: 'npx -y @modelcontextprotocol/server-kubernetes',
      status: 'warning',
      enabled: true,
      lastCheckedAt: '5m ago',
      lastError: 'Kubeconfig token expires in 2 hours',
      tools: [
        { name: 'list_pods', description: 'List pods in a namespace', readOnly: true },
        { name: 'describe_pod', description: 'Describe pod status and events', readOnly: true },
        { name: 'restart_deployment', description: 'Restart a deployment', readOnly: false },
      ],
    },
  ]);

  readonly executions = signal<AiExecutionRecord[]>([
    {
      id: 'ex-1001',
      prompt: 'Why did my latest deployment fail?',
      status: 'completed',
      provider: 'openai',
      startedAt: '2026-03-18T09:41:00Z',
      finishedAt: '2026-03-18T09:41:18Z',
      summary: 'Deploy failed due to missing ConfigMap key STRIPE_WEBHOOK_SECRET.',
      toolsUsed: ['jenkins.get_build', 'k8s.describe_pod', 'k8s.list_pods'],
      requiresApproval: false,
    },
    {
      id: 'ex-1002',
      prompt: 'Restart unhealthy checkout pods in production',
      status: 'awaiting_approval',
      provider: 'anthropic',
      startedAt: '2026-03-18T09:50:00Z',
      summary: 'Proposed restart of checkout-api deployment in production.',
      toolsUsed: ['k8s.list_pods'],
      requiresApproval: true,
      riskLevel: 'high',
    },
    {
      id: 'ex-1003',
      prompt: 'Show me unhealthy Kubernetes pods',
      status: 'completed',
      provider: 'openai',
      startedAt: '2026-03-18T08:12:00Z',
      finishedAt: '2026-03-18T08:12:09Z',
      summary: 'Found 2 unhealthy pods in checkout and monitoring namespaces.',
      toolsUsed: ['k8s.list_pods'],
      requiresApproval: false,
    },
    {
      id: 'ex-1004',
      prompt: 'Analyze the latest Jenkins build',
      status: 'failed',
      provider: 'ollama',
      startedAt: '2026-03-17T22:04:00Z',
      finishedAt: '2026-03-17T22:04:06Z',
      summary: 'Provider timeout while summarizing build logs.',
      toolsUsed: ['jenkins.get_build'],
      requiresApproval: false,
    },
  ]);

  updateIntegration(id: string, patch: Partial<McpIntegration>) {
    this.integrations.update((items) =>
      items.map((item) => (item.id === id ? { ...item, ...patch } : item)),
    );
  }

  addIntegration(integration: McpIntegration) {
    this.integrations.update((items) => [integration, ...items]);
  }
}
