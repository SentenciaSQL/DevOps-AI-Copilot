export type HealthStatus = 'healthy' | 'degraded' | 'critical' | 'unknown';
export type PipelineStatus = 'success' | 'failed' | 'running' | 'queued' | 'cancelled';
export type IncidentSeverity = 'critical' | 'high' | 'medium' | 'low';
export type IncidentStatus = 'open' | 'investigating' | 'mitigated' | 'resolved';
export type IntegrationStatus = 'connected' | 'warning' | 'disconnected' | 'error';
export type ExecutionStatus = 'completed' | 'running' | 'failed' | 'awaiting_approval' | 'cancelled';
export type RiskLevel = 'low' | 'medium' | 'high' | 'critical';
export type AiProvider = 'openai' | 'anthropic' | 'ollama';
export type ThemeMode = 'dark' | 'light';
export type EnvironmentName = 'Development' | 'Staging' | 'Production';

export interface MetricCard {
  title: string;
  value: string;
  delta: string;
  tone: 'ok' | 'warn' | 'danger' | 'neutral';
}

export interface ActivityItem {
  id: string;
  title: string;
  summary: string;
  time: string;
  category: 'ai' | 'pipeline' | 'infra' | 'incident';
}

export interface DeploymentSummary {
  id: string;
  service: string;
  version: string;
  environment: EnvironmentName;
  status: HealthStatus;
  updatedAt: string;
}

export interface K8sPod {
  name: string;
  namespace: string;
  status: HealthStatus;
  restarts: number;
  cpu: string;
  memory: string;
  node: string;
  age: string;
}

export interface K8sDeployment {
  name: string;
  namespace: string;
  ready: string;
  upToDate: number;
  available: number;
  status: HealthStatus;
}

export interface K8sService {
  name: string;
  namespace: string;
  type: string;
  clusterIp: string;
  ports: string;
}

export interface K8sNode {
  name: string;
  status: HealthStatus;
  roles: string;
  version: string;
  cpu: string;
  memory: string;
}

export interface K8sCluster {
  id: string;
  name: string;
  provider: string;
  region: string;
  version: string;
  status: HealthStatus;
  nodes: K8sNode[];
  namespaces: string[];
  pods: K8sPod[];
  deployments: K8sDeployment[];
  services: K8sService[];
}

export interface PipelineRun {
  id: string;
  name: string;
  repository: string;
  branch: string;
  buildNumber: number;
  status: PipelineStatus;
  duration: string;
  lastExecution: string;
  environment: EnvironmentName;
  stages: PipelineStage[];
  logs: string;
}

export interface PipelineStage {
  name: string;
  status: PipelineStatus;
  duration: string;
}

export interface Incident {
  id: string;
  title: string;
  severity: IncidentSeverity;
  affectedService: string;
  status: IncidentStatus;
  detectedAt: string;
  possibleRootCause: string;
  aiSummary: string;
  recommendedActions: string[];
}

export interface McpTool {
  name: string;
  description: string;
  readOnly: boolean;
}

export interface McpIntegration {
  id: string;
  name: string;
  kind: 'GitHub' | 'Jenkins' | 'Kubernetes' | 'Custom';
  transport: 'STREAMABLE_HTTP' | 'STDIO';
  endpoint: string;
  status: IntegrationStatus;
  enabled: boolean;
  lastCheckedAt: string;
  tools: McpTool[];
  lastError?: string;
}

export interface AiExecutionRecord {
  id: string;
  prompt: string;
  status: ExecutionStatus;
  provider: AiProvider;
  startedAt: string;
  finishedAt?: string;
  summary: string;
  toolsUsed: string[];
  requiresApproval: boolean;
  riskLevel?: RiskLevel;
}

export interface CopilotMessage {
  id: string;
  role: 'user' | 'assistant' | 'system';
  content: string;
  timestamp: string;
  tools?: CopilotToolEvent[];
  recommendations?: string[];
  proposedActions?: CopilotProposedAction[];
  technicalDetails?: string;
  expanded?: boolean;
}

export interface CopilotToolEvent {
  name: string;
  status: 'running' | 'success' | 'failed';
  durationMs?: number;
}

export interface CopilotProposedAction {
  id: string;
  label: string;
  riskLevel: RiskLevel;
  approvalStatus: 'pending' | 'approved' | 'rejected';
}

export interface WorkspacePreferences {
  theme: ThemeMode;
  defaultProvider: AiProvider;
  notificationsEnabled: boolean;
  compactSidebar: boolean;
}
