# DevOps AI Copilot

Modern AI-powered DevOps platform.

## Current status

- **Phase 1** complete: monorepo foundation, Spring Boot API, FastAPI AI service, Docker Compose.
- **Phase 2** complete: polished Angular SaaS shell and feature screens with simulated operational data.
- **Phase 3** complete: MCP server management, discovery, execution, and history (GitHub / Jenkins / Kubernetes).
- **Phase 4** complete: Java↔Python AI integration, provider routing, and SSE execution streaming.
- **Phase 5** in progress: DevOps intelligence analyzers and human approval workflows.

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

Services:
- Frontend: `http://localhost:4200`
- Backend API: `http://localhost:8080/api/v1/health`
- MCP servers: `http://localhost:8080/api/v1/mcp/servers`
- AI Service: `http://localhost:8090/health`
- PostgreSQL: `localhost:5432`
- Redis: `localhost:6379`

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
