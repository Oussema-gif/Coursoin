# Backup and recovery

Run from the checkout targeting the intended Compose project. In production export COMPOSE_FILE=compose.yaml:compose.production.yaml and set TLS_DIR. Protect local storage with disk encryption. The gzip file itself is **not encrypted** and includes accounts and tokens. Keep it private and outside Git. Do not perform schema changes during the dump.

```bash
BACKUP_DIR=backups infrastructure/scripts/backup.sh
gzip -t backups/SELECTED.sql.gz
```

The script uses a consistent InnoDB snapshot, verifies the compressed file and renames it after success. For optional off-host storage install AWS CLI v2 and export BACKUP_BUCKET using the Terraform output. It uploads under mysql/ using [SSE-S3](https://docs.aws.amazon.com/AmazonS3/latest/userguide/UsingServerSideEncryption.html). The EC2 policy grants PutObject only. Use a separate recovery identity to read an object. Review version retention and storage cost. Schedule backups externally and alert on missed runs. Without scheduling, recovery is limited to the last manual copy.

## Restore rehearsal

Use a new isolated development project, a trusted dump from a synthetic installation and the matching application version. Never pipe a dump into a running database with records you intend to keep. The dump can replace tables.

```bash
export COMPOSE_PROJECT_NAME=coursoin-restore-$(date +%s) WEB_PORT=18183
docker compose -f compose.yaml up -d --wait db
set -o pipefail
gzip -dc backups/SELECTED.sql.gz | docker compose -f compose.yaml exec -T db sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -ucoursoin coursoin'
docker compose -f compose.yaml exec -T db sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -ucoursoin coursoin -e "SELECT COUNT(*) FROM patient; SELECT COUNT(*) FROM payment;"'
```

Compare the source counts and [invariants](DATABASE.md). For a recovery host restore the original domain and configuration, disable administrator bootstrap, rotate the signing secret and revoke restored refresh tokens before admitting traffic. Start the API and web services, verify Flyway and sign in with the recovered account. Record elapsed recovery time. Retain the previous host until the new copy passes checks. Stop rehearsal containers with `docker compose -f compose.yaml down` and unset the project variables. Retain volumes until their owner approves disposal.
