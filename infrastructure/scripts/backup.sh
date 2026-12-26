#!/usr/bin/env bash
set -euo pipefail
umask 077
dir=${BACKUP_DIR:-backups}
mkdir -p "$dir"
name="coursoin-$(date -u +%Y%m%dT%H%M%SZ).sql.gz"
tmp=$(mktemp "$dir/partial.XXXXXX")
trap 'rm -f "$tmp"' EXIT
docker compose exec -T db sh -ec 'MYSQL_PWD="$MYSQL_PASSWORD" exec mysqldump -u coursoin --no-tablespaces --single-transaction --set-gtid-purged=OFF --skip-lock-tables coursoin' | gzip >"$tmp"
gzip -t "$tmp"
mv "$tmp" "$dir/$name"
if [[ -n ${BACKUP_BUCKET:-} ]]; then
  aws s3 cp "$dir/$name" "s3://$BACKUP_BUCKET/mysql/$name" --sse AES256
fi
echo "$dir/$name"
