#!/usr/bin/env bash
# Logical backup of the Copilot Postgres database.
# Usage (Compose): docker compose exec postgres /scripts/backup-postgres.sh
# Or host: POSTGRES_HOST=localhost ./infrastructure/scripts/backup-postgres.sh
set -euo pipefail

HOST="${POSTGRES_HOST:-localhost}"
PORT="${POSTGRES_PORT:-5432}"
USER="${POSTGRES_USER:-devops}"
DB="${POSTGRES_DB:-devops_ai_copilot}"
OUT_DIR="${BACKUP_DIR:-./backups}"
STAMP="$(date -u +%Y%m%dT%H%M%SZ)"
FILE="${OUT_DIR}/devops_ai_copilot_${STAMP}.sql.gz"

mkdir -p "${OUT_DIR}"
echo "Writing ${FILE} ..."
if command -v pg_dump >/dev/null 2>&1; then
  PGPASSWORD="${POSTGRES_PASSWORD:-devops}" pg_dump -h "${HOST}" -p "${PORT}" -U "${USER}" -d "${DB}" --no-owner --no-acl | gzip -c > "${FILE}"
else
  # Inside the postgres container image
  pg_dump -U "${USER}" -d "${DB}" --no-owner --no-acl | gzip -c > "${FILE}"
fi
echo "Backup complete: ${FILE}"
ls -lh "${FILE}"
