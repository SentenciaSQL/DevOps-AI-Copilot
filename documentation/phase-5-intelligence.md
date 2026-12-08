# Phase 5 — DevOps Intelligence

## Goal

Add practical DevOps intelligence workflows:

- pipeline analysis
- Kubernetes health analysis
- log investigation
- incident investigation
- AI recommendations
- human approval for risky operations

## Java-owned analyzers

Endpoints:

- `POST /api/v1/intelligence/pipelines/analyze`
- `POST /api/v1/intelligence/kubernetes/health`
- `POST /api/v1/intelligence/logs/investigate`
- `POST /api/v1/intelligence/incidents/investigate`

These use deterministic heuristics over provided evidence. They do not invent live MCP mutation success.

## Approval workflow

Endpoints:

- `GET /api/v1/approvals`
- `POST /api/v1/approvals`
- `POST /api/v1/approvals/{id}/approve`
- `POST /api/v1/approvals/{id}/reject`
- `POST /api/v1/approvals/{id}/execute`

Rules:

- Risky incident actions create `PENDING` approvals
- Only `APPROVED` items can execute
- Execution goes through Java MCP authorization (`approveMutating=true`)
- If no MCP server/tool is linked or reachable, execution fails explicitly
