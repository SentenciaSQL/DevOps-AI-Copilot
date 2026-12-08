# Phases 11–12 — Scale, Launch Experience

## Phase 11 — Scalability and infrastructure

Production-shaped assets without inventing a full platform ops stack:

- `docker-compose.prod.yml` — prod profile, Redis AOF, JSON log rotation, secret-required env vars, nginx frontend
- `frontend/angular-app/Dockerfile.prod` + `nginx.conf` — static Angular build with `/api` proxy
- `infrastructure/k8s/` — namespace, config, secrets example, postgres/redis/backend/ai/frontend, HPA, ingress
- Redis AI job queue (`DEVOPS_AI_QUEUE_MODE=redis|local`) with after-commit enqueue + worker
- Readiness: `GET /api/v1/health/ready` (DB + Redis)
- Redis ops: `GET /api/v1/ops/redis` (OWNER/ADMIN)
- `application-prod.yml` — `ddl-auto: validate`, JSON console logging, graceful shutdown
- `infrastructure/scripts/backup-postgres.sh` — `pg_dump | gzip`

Honesty notes:

- Local Compose still defaults to `queue.mode=local` (in-process executor).
- Prod/K8s use Redis queue so multiple backend replicas can share AI work.
- STDIO MCP remains multi-replica hostile; prefer STREAMABLE_HTTP in clusters.
- In-cluster Postgres/Redis manifests are demos — managed services are recommended for real production.

## Phase 12 — Product experience and launch

### Onboarding

- `GET/POST /api/v1/onboarding`, `/steps`, `/projects`
- Guided checklist: org → first project → GitHub/Jenkins/Kubernetes → first AI interaction
- Project creation persists `projects` + owner membership and updates org `settings_json.onboarding`

### Integration marketplace

- `GET /api/v1/marketplace`
- Catalog for GitHub / Jenkins / Kubernetes / Custom with capabilities, instructions, connection status, tools (`LIVE_DISCOVERED` vs `REFERENCE_CATALOG`)

### Automation templates

- Seeded templates + `GET /api/v1/automation-templates` + `POST /{code}/apply`
- Apply creates a normal automation rule (mutating MCP still requires approval)

### Product analytics

- `POST/GET /api/v1/analytics/events`, `GET /api/v1/analytics/summary`
- Categories: `USER_ACTIVITY`, `AI_USAGE`, `MCP_EXECUTION`, `INTEGRATION_USAGE`
- Summary blends product events with operational totals

### Angular

- Pages: Onboarding, Marketplace, Analytics
- Automations page lists/applies templates
- Nav entries wired in the shell

### Documentation

- User / integration / deployment guides under `documentation/`
- This file + architecture roadmap status update
