# DevOps AI Copilot - Architecture, Contracts, and Phase 1 Roadmap

## 1) Requirements analysis summary

DevOps AI Copilot is a modular SaaS-style platform where:
- **Angular frontend** delivers a polished operator experience.
- **Java backend** owns business logic, authorization, persistence, and auditing.
- **Python AI service** handles LLM + MCP orchestration with a simple LangGraph workflow.

MVP priorities:
1. Professional dashboard shell and core navigation.
2. Secure backend foundation with project/context model and RBAC primitives.
3. AI service with clear, educational implementation.
4. Docker Compose local stack with PostgreSQL + Redis.

## 2) Final architecture

### Monorepo layout

- `frontend/angular-app`: Angular app (signals, router, Tailwind, reusable components).
- `backend/`
  - `api-service`: Spring Boot application and REST controllers.
  - `core-domain`: JPA entities and domain services contracts.
  - `security`: Spring Security configuration and auth abstractions.
  - `integrations`: MCP integration abstractions and provider adapters.
- `ai/agent-service`: FastAPI + LangGraph service for AI requests.
- `infrastructure/`: Docker assets and helper scripts.

### Runtime architecture

1. Frontend calls backend REST + SSE endpoints.
2. Backend validates user/project/environment permissions.
3. Backend requests AI analyses from Python service.
4. Python service runs simple LangGraph flow and optional MCP tool calls.
5. Backend stores execution history + audit logs and returns user-facing response.

### Key design constraints

- Backend is a **modular monolith** (no unnecessary microservices).
- Python remains intentionally simple and educational.
- MCP is used for external DevOps tools (GitHub, Jenkins, Kubernetes).

## 3) Initial database entities

1. `users`
   - id, email, display_name, password_hash, role, created_at
2. `projects`
   - id, name, slug, description, created_at
3. `project_memberships`
   - id, project_id, user_id, role
4. `environments`
   - id, project_id, name (DEV/STAGING/PROD), active
5. `integration_connections`
   - id, project_id, kind (GITHUB/JENKINS/KUBERNETES/MCP_GENERIC), name, status, config_encrypted
6. `mcp_servers`
   - id, project_id, name, transport_type (STREAMABLE_HTTP/STDIO), endpoint_or_command, allowlisted, enabled
7. `mcp_tools`
   - id, mcp_server_id, tool_name, description, read_only
8. `ai_executions`
   - id, project_id, user_id, prompt, status, provider, started_at, finished_at, response_summary
9. `ai_execution_events`
   - id, execution_id, event_type, payload_json, created_at
10. `operation_approvals`
    - id, execution_id, operation_name, risk_level, status, approver_user_id, decided_at
11. `audit_logs`
    - id, project_id, actor_user_id, action, target_type, target_id, metadata_json, created_at

## 4) Communication contracts

### Angular -> Java (REST)

- `GET /api/v1/overview`
  - dashboard cards and charts.
- `GET /api/v1/integrations`
  - integration cards/status.
- `POST /api/v1/ai/executions`
  - starts an AI request.
- `GET /api/v1/ai/executions/{id}/stream` (SSE)
  - execution progress events.

### Java -> Python (internal HTTP)

- `POST /v1/ai/execute`

Request:
```json
{
  "requestId": "uuid",
  "projectId": "uuid",
  "environment": "PRODUCTION",
  "userPrompt": "Show unhealthy pods",
  "availableTools": ["k8s.list_pods", "k8s.describe_pod"],
  "provider": "openai"
}
```

Response:
```json
{
  "requestId": "uuid",
  "status": "COMPLETED",
  "summary": "2 pods are unhealthy...",
  "findings": ["payment-api-7d8 is CrashLoopBackOff"],
  "recommendedActions": ["Inspect recent deployment diff"],
  "toolCalls": [
    {"toolName": "k8s.list_pods", "status": "SUCCESS", "durationMs": 180}
  ],
  "requiresApproval": false
}
```

## 5) Initial dependencies and versions

### Frontend
- Angular `21.x`
- TypeScript `5.9+`
- Tailwind CSS `4.x`
- Lucide Angular `latest`
- Apache ECharts `latest`
- Monaco Editor `latest`
- xterm.js `latest` (only where terminal required)

### Backend
- Java `21` (LTS; Docker Temurin 21)
- Spring Boot `3.5.x`
- Spring Security, Web, Validation, Data JPA
- PostgreSQL driver `42.7.x`
- Redis client (Spring Data Redis)
- Spring AI MCP Client `latest compatible`

### AI service
- Python `3.13`
- FastAPI `0.116+`
- LangGraph `0.3+`
- Pydantic `2.11+`
- openai `latest`
- anthropic `latest`
- mcp (official Python SDK)

## 6) Implementation roadmap

### Phase 1 (implemented here)
- Monorepo scaffold.
- Angular SaaS shell and dashboard with realistic mock data.
- Spring Boot modular foundation + initial endpoints.
- FastAPI AI service + simple LangGraph workflow.
- Docker Compose with Postgres + Redis + backend + ai + frontend.

### Phase 2
- Expand frontend feature screens and interactions.
- Add backend persisted entities and role-aware data filtering.

### Phase 3
- Real MCP integration lifecycle (registration, discovery, execution history), starting with GitHub.

### Phase 4
- Streamed AI execution from backend to frontend with live progress and tool timeline.

### Phase 5
- Incident investigation intelligence, approvals for risky operations, richer recommendations.

## Phase 2 status (Dashboard and UI)

Implemented in `frontend/angular-app`:

- Polished application shell with collapsible sidebar, project/environment selectors, global search, notifications, and profile chip.
- Design system: dark default theme, optional light theme, Sora + IBM Plex Sans typography, restrained accent, reusable cards/buttons/fields.
- Shared components: status badges, page headers, metric cards, ECharts line charts, Monaco-backed log viewer with fallback.
- Feature screens with realistic simulated data:
  - Overview dashboard with metrics, charts, deployments, integrations, AI activity, incidents.
  - AI Copilot conversational UI with tool timeline, recommendations, expandable technical details, and approval controls.
  - Infrastructure inventory (cluster/nodes/namespaces/pods/deployments/services).
  - Pipelines list + stage detail + execution logs.
  - Incidents board with AI investigation summaries.
  - MCP Integrations management (add/configure/enable/test/discover tools).
  - Execution History ledger.
  - Settings (AI provider, theme, notifications, project defaults, security posture).
- Clear labeling that data is simulated until Phase 3 MCP and Phase 4 AI wiring.


## Phase 3 status (MCP integration)

Implemented:

- Persisted MCP server/tool/execution entities and repositories.
- First-party Streamable HTTP and STDIO MCP clients (JSON-RPC).
- Java APIs for register/update/test/discover/execute/history.
- GitHub, Jenkins, and Kubernetes adapters with seeded registrations.
- Clear LIVE_DISCOVERED vs REFERENCE_CATALOG data modes.
- Mutating tool approval gate in Java.
- Python AI service invokes tools through Java MCP APIs.
- Angular Integrations + Execution History screens wired to backend APIs with explicit offline fallback.

See `documentation/phase-3-mcp.md`.


## Phase 4 status (AI integration)

Implemented:

- Real OpenAI / Anthropic / Ollama provider routing with explicit FALLBACK mode.
- Python SSE stream endpoint `/v1/ai/execute/stream`.
- Java AI execution persistence + event log + SSE proxy endpoint.
- Angular Copilot wired to live execution streaming via Java.
- Denied mutating MCP tools create approval records.


## Phase 5 status (DevOps intelligence)

Implemented:

- Java analyzers for pipelines, Kubernetes health, logs, and incidents.
- Human approval workflow APIs (approve/reject/execute).
- Incident investigation creates pending approvals for risky actions.
- Angular wiring on Pipelines, Incidents, Infrastructure, and Execution History.


## Phases 6–8 status

- Phase 6: JWT auth, RBAC roles, org/project membership, MCP secret encryption, audit logs, execution policies.
- Phase 7: RCA investigations (confirmed vs hypothesis), deployment risk analysis, token/cost tracking.
- Phase 8: Actuator/Prometheus metrics, observability dashboard API/UI, optional Prometheus/Grafana Compose profile.


## Phases 9–10 status

- Phase 9: automation rules/triggers/runs with approval-gated MCP actions.
- Phase 10: organization admin, invitations, subscription plans/limits, Stripe checkout scaffold.


## Phases 11–12 status

- Phase 11: prod Compose, nginx frontend image, K8s manifests + HPA, Redis AI queue, readiness/backup/logging/env profiles.
- Phase 12: onboarding wizard, marketplace catalog, automation templates, product analytics, user/integration/deployment docs.

Details: `documentation/phase-11-12.md`.
