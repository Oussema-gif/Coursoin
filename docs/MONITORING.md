# Local monitoring

Run `docker compose --profile monitoring up -d --wait`. Prometheus at http://127.0.0.1:9090 scrapes api:8080/actuator/prometheus every 15 seconds. Grafana at http://127.0.0.1:3000 uses admin and the generated GRAFANA_PASSWORD. Open **Coursoin operations** or /d/coursoin. For a cloud host use an authenticated Session Manager port tunnel. Never publish these ports, MySQL or the raw Actuator endpoint.

Prometheus retention is bounded to 48 hours or 512 MB. Treat local history and dashboard edits as disposable. The dashboard JSON and datasource configuration are provisioned from infrastructure/monitoring. Stop optional containers with `docker compose --profile monitoring stop grafana prometheus`.

| Signal | Interpretation |
|---|---|
| up | Scrape reachability. Verify public readiness separately. |
| Requests, p95 and 5xx fraction | Five-minute rates and histogram quantiles. No traffic can produce empty charts. |
| JVM memory and process CPU | Compare sustained changes with request volume. |
| Hikari active and pending | A growing wait queue warrants checking slow transactions and locks. |

Check Targets in Prometheus and run `up{job="coursoin"}`. Generate real traffic by opening the patient directory. Check `docker compose logs --tail 50 api` for ECS JSON and correlation IDs. HTTP labels use route templates. Avoid names, identifiers, query strings, payloads or tokens in labels and logs. Leave SQL binding logs disabled. Database error output needs review before sharing. There is no alert delivery or external uptime monitor.
