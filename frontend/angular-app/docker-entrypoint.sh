#!/bin/sh
set -eu

BACKEND_HOST="${BACKEND_HOST:-backend}"
BACKEND_PORT="${BACKEND_PORT:-8080}"
PROXY_TARGET="${PROXY_TARGET:-http://${BACKEND_HOST}:${BACKEND_PORT}}"

echo "Configuring Angular proxy target: ${PROXY_TARGET}"
cat > /app/proxy.conf.json <<EOF
{
  "/api": {
    "target": "${PROXY_TARGET}",
    "secure": false,
    "changeOrigin": true,
    "logLevel": "info"
  }
}
EOF

echo "Waiting for backend DNS/health at ${BACKEND_HOST}:${BACKEND_PORT}..."
i=0
while [ "$i" -lt 90 ]; do
  if getent hosts "$BACKEND_HOST" >/dev/null 2>&1; then
    if wget -qO- "http://${BACKEND_HOST}:${BACKEND_PORT}/api/v1/health" >/dev/null 2>&1; then
      echo "Backend is healthy."
      exec npm run start
    fi
    echo "Backend host resolved; waiting for /api/v1/health..."
  else
    echo "Backend host '${BACKEND_HOST}' not resolvable yet (is the API container running?)."
  fi
  i=$((i + 1))
  sleep 2
done

echo "Timed out waiting for backend. Recent hint: run 'docker compose logs backend'."
exit 1
