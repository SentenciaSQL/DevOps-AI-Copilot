# Deployment guide

## Local development

```bash
docker compose up --build
```

- Frontend `http://localhost:4200` (dev server + proxy wait)
- API `http://localhost:8080/api/v1/health`
- Ready probe `http://localhost:8080/api/v1/health/ready`

## Production Compose

Required env:

- `POSTGRES_PASSWORD`
- `DEVOPS_JWT_SECRET`
- `DEVOPS_INTERNAL_TOKEN`
- `DEVOPS_SECRETS_KEY`

```bash
export POSTGRES_PASSWORD=... DEVOPS_JWT_SECRET=... DEVOPS_INTERNAL_TOKEN=... DEVOPS_SECRETS_KEY=...
./infrastructure/scripts/start-prod.sh
# or: docker compose -f docker-compose.prod.yml up --build -d
```

Frontend serves on `${FRONTEND_PORT:-8088}` via nginx.

AI queue mode is Redis (`DEVOPS_AI_QUEUE_MODE=redis`).

## Kubernetes

See `infrastructure/k8s/README.md`.

```bash
cp infrastructure/k8s/secret.example.yaml infrastructure/k8s/secret.yaml
# edit secrets + image names
kubectl apply -k infrastructure/k8s
```

## Backups

```bash
./infrastructure/scripts/backup-postgres.sh
# or inside Compose postgres container with /scripts/backup-postgres.sh mounted in prod compose
```

## Configuration profiles

| Profile | Notes |
|---------|-------|
| default | `ddl-auto: update`, AI queue `local` |
| `prod` | `ddl-auto: validate`, JSON logs, Redis queue |

## Centralized logging

Prod containers use Docker `json-file` rotation. Backend prod profile emits JSON console lines suitable for collection by Fluent Bit / Loki / CloudWatch agents (not bundled here).
