# DevOps AI Copilot

Modern AI-powered DevOps platform.

## Current status

- **Phase 1** complete: monorepo foundation, Spring Boot API, FastAPI AI service, Docker Compose.
- **Phase 2** complete: polished Angular SaaS shell and feature screens with simulated operational data.
- **Phase 3** complete: MCP server management, discovery, execution, and history (GitHub / Jenkins / Kubernetes).
- **Phase 4** complete: Java↔Python AI integration, provider routing, and SSE execution streaming.
- **Phase 5** complete: DevOps intelligence analyzers and human approval workflows.
- **Phases 6–8** complete: JWT/RBAC security, RCA/deployment intelligence, observability (Prometheus profile).
- **Phases 9–10** complete: automation workflows + org/billing multi-tenancy with plan limits.
- **Phases 11–12** complete: prod/K8s scale assets + onboarding/marketplace/templates/analytics/docs.

## Monorepo

- `frontend/angular-app` — Angular SaaS UI
- `backend` — modular Spring Boot backend
- `ai/agent-service` — educational FastAPI + LangGraph service
- `infrastructure` — docker and scripts
- `documentation` — architecture and roadmap

## Quick start

```bash
docker compose up --build
```

Demo login: `admin@devops.local` / `Admin123!`

Services:
- Frontend: `http://localhost:4200`
- Backend API: `http://localhost:8080/api/v1/health`
- Prometheus (optional profile): `http://localhost:9090`
- MCP servers: `http://localhost:8080/api/v1/mcp/servers`
- AI Service: `http://localhost:8090/health`
- PostgreSQL: `localhost:5432`
- Redis: `localhost:6379`

### Backend only

Requires **JDK 21+** and Maven 3.9+:

```bash
cd backend
mvn -pl api-service -am package -DskipTests
```

If you still see `maven:3.9.9-eclipse-temurin-25: not found`, your clone is stale:

```bash
git checkout main
git pull origin main
```

### Frontend only

```bash
cd frontend/angular-app
npm install
npm start
```

The Angular dev server proxies `/api` to the backend (`proxy.conf.json`).

## MCP notes

- Java owns MCP authorization, allowlisting, and execution history.
- Until a real MCP endpoint is reachable, tools may appear as `REFERENCE_CATALOG` only.
- Failed connection/discovery/execution responses are explicit failures, not fake successes.
- Details: `documentation/phase-3-mcp.md`

## AI notes

- Details: `documentation/phase-4-ai.md`

- Intelligence notes: `documentation/phase-5-intelligence.md`

- Security / RCA / Observability: `documentation/phase-6-7-8.md`

- Automation / tenancy: `documentation/phase-9-10.md`

- Scale / launch: `documentation/phase-11-12.md`
- User guide: `documentation/user-guide.md`
- Integrations: `documentation/integration-guide.md`
- Deployment: `documentation/deployment-guide.md`

### Production Compose

```bash
export POSTGRES_PASSWORD=... DEVOPS_JWT_SECRET=... DEVOPS_INTERNAL_TOKEN=... DEVOPS_SECRETS_KEY=...
docker compose -f docker-compose.prod.yml up --build -d
```

Kubernetes starter manifests: `infrastructure/k8s/`.


## Troubleshooting

### Frontend proxy: `getaddrinfo ENOTFOUND backend`
The Angular container proxies `/api` to the `backend` Compose service. This error means the API container is not running/resolvable.

```bash
docker compose ps
docker compose logs backend --tail=200
docker compose up --build
```

Local `npm start` (outside Compose) uses `proxy.conf.json` → `http://localhost:8080`.
