#!/usr/bin/env bash
set -euo pipefail
umask 077
set -C
{
  for key in MYSQL_PASSWORD MYSQL_ROOT_PASSWORD JWT_SECRET ADMIN_PASSWORD GRAFANA_PASSWORD; do
    printf '%s=%s\n' "$key" "$(openssl rand -hex 32)"
  done
  grep -E '^(WEB_PORT|DOMAIN)=' .env.example
} > .env
