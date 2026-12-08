# DevOps AI Copilot

Modern AI-powered DevOps platform.

## Current status

- **Phase 1** complete: monorepo foundation, Spring Boot API, FastAPI AI service, Docker Compose.
- **Phase 2** in progress on UI: polished Angular SaaS shell and feature screens with realistic simulated data.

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
- AI Service: `http://localhost:8090/health`
- PostgreSQL: `localhost:5432`
- Redis: `localhost:6379`

### Frontend only

```bash
cd frontend/angular-app
npm install
npm start
```

## Notes

- Phase 2 UI uses realistic **simulated** operational data.
- Real MCP integrations arrive in Phase 3.
- Real LLM + streaming wiring arrives in Phase 4.
- Backend owns authorization, persistence, and approvals.
