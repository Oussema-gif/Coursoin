# Verification and delivery

.github/workflows/verify.yml runs on pushes and pull requests with read-only repository access. The backend job uses Temurin 21, Maven caching, Surefire and Docker-backed MySQL tests, then archives the jar. The frontend job uses Node 22, npm ci, lint, types, build, real Compose services, synthetic API checks, SQL assertions and Chromium. The infrastructure job validates Compose, builds both images and validates Terraform with the backend disabled.

Run from the repository root with a **fresh** development project. The SQL checks expect one run. The browser booking test assumes doctor 1 and a seeded visit.

```bash
(cd backend && mvn -B verify)
(cd frontend && npm ci && npm run lint && npm run typecheck && npm run build && npx playwright install chromium)
test -f .env || infrastructure/scripts/init-env.sh
export COMPOSE_PROJECT_NAME=coursoin-test-$(date +%s) WEB_PORT=18182
docker compose up --build --wait
export ADMIN_PASSWORD=$(sed -n 's/^ADMIN_PASSWORD=//p' .env)
bash backend/scripts/e2e-smoke-test.sh
infrastructure/scripts/verify-demo.sh
npm --prefix frontend test
docker compose down
unset ADMIN_PASSWORD COMPOSE_PROJECT_NAME WEB_PORT
(cd infrastructure/terraform && terraform fmt -check && terraform init -backend=false && terraform validate)
```

Avoid publishing Playwright error contexts, environment dumps and exports. No automatic release, image publishing or deployment runs here. A reviewer should approve a tested commit, check schema compatibility, back up, build on the host and verify HTTPS before opening access.
