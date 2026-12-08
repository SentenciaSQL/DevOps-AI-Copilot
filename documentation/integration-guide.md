# Integration guide

## Supported MCP kinds

- `GITHUB` — PRs, Actions, repositories, issues
- `JENKINS` — jobs, builds, logs, gated triggers
- `KUBERNETES` — pods/deployments inventory and restart (approval)
- `CUSTOM` — any MCP HTTP endpoint with explicit allowlisting

## Connection checklist

1. Create server via UI or `POST /api/v1/mcp/servers`.
2. Prefer `STREAMABLE_HTTP` for shared/prod environments.
3. Store secrets only through `credentialsSecret` (encrypted at rest).
4. Test connection → Discover tools → keep allowlist tight.
5. Marketplace shows `LIVE_DISCOVERED` only after successful discovery; otherwise `REFERENCE_CATALOG`.

## Transports

| Transport | Use |
|-----------|-----|
| STREAMABLE_HTTP | Default for Docker/K8s multi-replica |
| STDIO | Local single-process demos only |

## Execution policy

- Read-only tools may run when allowlisted.
- Mutating tools create approvals; execution continues only after approve.
- Python AI calls tools through Java — never bypasses RBAC.
