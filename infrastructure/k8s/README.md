# Kubernetes manifests (Phase 11)

Minimal production-shaped layout. Replace images and secrets before apply.

```bash
cp secret.example.yaml secret.yaml
# edit secret.yaml
kubectl apply -k .
```

Notes:
- Backend HPA scales on CPU; AI executions use Redis queue mode (`DEVOPS_AI_QUEUE_MODE=redis`).
- STDIO MCP transports are multi-replica hostile — prefer STREAMABLE_HTTP in shared clusters.
- Postgres/Redis here are for demos; managed services are recommended for real production.
