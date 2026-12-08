# Phases 6–8 — Security, Advanced AI, Observability

## Phase 6 — Production security and reliability

Implemented:

- JWT authentication (`/api/v1/auth/login`, `/register`, `/me`)
- Seeded demo user: `admin@devops.local` / `Admin123!`
- Role model: OWNER / ADMIN / OPERATOR / VIEWER
- Organization + project membership + environments
- Flyway foundation migration `V1__phase6_security_foundation.sql`
- Audit log API (`/api/v1/observability/audit`)
- MCP credential encryption at rest (AES-GCM)
- MCP execution policy guards (shell/metachar blocking, mutating approval required)
- Java ↔ Python internal token (`X-Internal-Token`)
- Angular login page, auth interceptor, route guards

## Phase 7 — Advanced AI intelligence

Implemented:

- RCA endpoint `/api/v1/rca/investigate` with confirmed findings vs AI hypotheses
- Investigation persistence + related-service lookup
- Deployment risk analysis `/api/v1/rca/deployments/analyze`
- Python `/v1/ai/rca` enrichment workflow (hypothesis-only)
- Token/cost estimates on AI completion + RCA records
- Incidents UI: Heuristic investigate + Full RCA

## Phase 8 — Observability

Implemented:

- Spring Actuator + Prometheus metrics (`/actuator/prometheus`)
- Observability dashboard API aggregating MCP/AI/approvals/investigations
- Angular Observability page
- Optional Compose profile `observability` with Prometheus + Grafana

```bash
docker compose --profile observability up --build
```

## Honest limitations

- Incident/pipeline inventory tables in the UI may still show Phase 2 mock rows; RCA/intelligence APIs are live.
- pgvector is not introduced yet (PostgreSQL text history is used).
- Loki/OpenTelemetry collectors are prepared architecturally via metrics + audit; full OTel agent wiring can follow when deploying to Kubernetes.
