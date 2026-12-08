# Phases 9–10 — Automation and SaaS Tenancy

## Phase 9 — Intelligent automation

APIs:

- `GET/POST /api/v1/automations`
- `PUT /api/v1/automations/{id}`
- `POST /api/v1/automations/{id}/enable|disable|trigger`
- `GET /api/v1/automations/runs`
- `POST /api/v1/automations/events/{triggerType}`

Trigger types:

- `JENKINS_PIPELINE_FAILED`
- `KUBERNETES_UNHEALTHY`
- `INFRA_ALERT_THRESHOLD`
- `MANUAL`

Actions never auto-remediate mutating MCP tools. `RUN_MCP_TOOL` always creates an `OperationApproval`.

Angular: **Automations** page.

## Phase 10 — Multi-tenancy and monetization

- Organization settings + members + invitations
- Tenant isolation for MCP servers by `organizationId`
- Subscription plans seeded from DB: `FREE`, `PRO`, `TEAM`, `ENTERPRISE`
- Configurable limits enforced for users, projects, MCP connections, AI executions, automations
- Stripe checkout/webhook scaffolding (no invented live charges; enable via `STRIPE_ENABLED`)

APIs:

- `/api/v1/organization/**`
- `/api/v1/billing/plans`
- `/api/v1/billing/subscription`
- `/api/v1/billing/stripe/checkout`
- `/api/v1/billing/stripe/webhook`

Angular: **Organization** page.
