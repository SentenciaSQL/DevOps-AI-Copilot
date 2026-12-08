# Phase 3 — MCP Integration

## Goal

Make MCP the real integration mechanism for GitHub, Jenkins, and Kubernetes, with:

- server registration
- connection testing
- tool discovery
- authorized tool execution
- execution history / error handling

## Ownership boundary

- **Java backend** owns authorization, allowlisting, persistence, and audit/execution history.
- **Python AI service** may request tool execution only through Java MCP APIs.
- **Angular UI** manages integrations through Java REST endpoints.

## Transports

- `STREAMABLE_HTTP` for remote MCP servers (default for GitHub and Jenkins)
- `STDIO` for local development servers (default for Kubernetes)

## API surface

- `GET /api/v1/mcp/servers`
- `POST /api/v1/mcp/servers`
- `PUT /api/v1/mcp/servers/{id}`
- `DELETE /api/v1/mcp/servers/{id}`
- `POST /api/v1/mcp/servers/{id}/test`
- `POST /api/v1/mcp/servers/{id}/discover`
- `POST /api/v1/mcp/servers/{id}/tools/{toolName}/execute`
- `GET /api/v1/mcp/executions`
- `GET /api/v1/mcp/catalog?kind=GITHUB|JENKINS|KUBERNETES|CUSTOM`

## Data modes (important)

- `LIVE_DISCOVERED` — tools returned by a successful MCP `tools/list`
- `REFERENCE_CATALOG` — expected provider tools shown before a live discovery succeeds
- Simulated AI/UI fallback data is labeled explicitly when the backend is offline

A connection/discovery/execution call that cannot reach a real MCP server returns an explicit failure. The platform does **not** pretend the call succeeded.

## Seeded servers

On startup the API seeds disconnected registrations for:

1. GitHub MCP (Streamable HTTP)
2. Jenkins MCP (Streamable HTTP)
3. Kubernetes MCP (STDIO)

Configure real endpoints/credentials in your environment, then use **Test connection** and **Discover tools**.

## Security rules in this phase

- Disabled or non-allowlisted servers cannot be used
- Read-only tools may execute when authorized
- Mutating tools require `approveMutating=true`
- AI service never auto-approves mutating tools
