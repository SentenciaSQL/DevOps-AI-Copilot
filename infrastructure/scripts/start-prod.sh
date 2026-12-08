#!/usr/bin/env bash
set -euo pipefail
ROOT="$(cd "$(dirname "$0")/../.." && pwd)"
cd "$ROOT"
if [[ -z "${POSTGRES_PASSWORD:-}" || -z "${DEVOPS_JWT_SECRET:-}" || -z "${DEVOPS_INTERNAL_TOKEN:-}" || -z "${DEVOPS_SECRETS_KEY:-}" ]]; then
  echo "Set POSTGRES_PASSWORD, DEVOPS_JWT_SECRET, DEVOPS_INTERNAL_TOKEN, DEVOPS_SECRETS_KEY before starting prod compose."
  exit 1
fi
docker compose -f docker-compose.prod.yml up --build -d
