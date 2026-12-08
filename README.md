# DevOps AI Copilot

Modern AI-powered DevOps platform foundation.

## Monorepo

- `frontend/angular-app` - Angular SaaS UI shell + dashboard.
- `backend` - modular Spring Boot backend (modular monolith style).
- `ai/agent-service` - simple educational FastAPI + LangGraph service.
- `infrastructure` - docker and scripts.
- `documentation` - architecture and implementation docs.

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

## Notes

- Some data in the UI is realistic mock data for MVP screens.
- Backend owns authorization, persistence, and approvals.
- Python service is intentionally simple and educational.
