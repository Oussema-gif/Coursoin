#!/usr/bin/env bash
# Create a fresh development project on each reset. Never drop an existing database.
set -euo pipefail
cd "$(dirname "$0")/../.."
[[ -f .env ]] || infrastructure/scripts/init-env.sh
unset COMPOSE_FILE
export WEB_PORT=${DEMO_PORT:-8181}
export COMPOSE_PROJECT_NAME=coursoin-demo-$(date +%s)
docker compose -f compose.yaml up -d --wait --build
echo "Stop with docker compose -p $COMPOSE_PROJECT_NAME -f compose.yaml down"
export ADMIN_PASSWORD=$(sed -n 's/^ADMIN_PASSWORD=//p' .env)
bash backend/scripts/e2e-smoke-test.sh
infrastructure/scripts/verify-demo.sh
