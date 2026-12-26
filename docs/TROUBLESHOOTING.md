# Troubleshooting

| Symptom | Check |
|---|---|
| Compose rejects !override | Upgrade the Compose plugin to 2.24.4 or later. Validate with config -q. |
| Database stays unhealthy | Check docker compose logs db locally. Ensure .env still matches the volume. Generating new passwords does not change initialized MySQL accounts. |
| API fails during startup | Check profiles, Flyway history and JDBC driver selection. A MySQL 8.4 support warning appeared in local tests. Migration and ORM validation succeeded. Investigate any actual validation error before proceeding. |
| Browser login fails but curl works | Check exact scheme, hostname and port in allowed origins. Use 127.0.0.1 or localhost for development. Clear old site data after upgrading. |
| Dashboard shows no appointments | It counts today in UTC. The demo creates one visit on its UTC run date and a follow-up seven days later. |
| Login or refresh returns 429 | Wait for the interval in the Retry-After header. Check that the trusted proxy preserves distinct client addresses. |
| Booking or dispensing returns 409 | Refresh current records before deciding whether to retry. Never repeat a payment or adjustment blindly. |
| Grafana shows empty graphs | Check the Prometheus target, wait two scrapes and generate real requests. Check local ports 3000 and 9090. |
| Browser tests fail on a reused database | Use the fresh project instructions. The booking test creates an additional visit. |
| HTTPS startup fails | Check host clock, certificate chain, DNS, SELinux labels and key readability by container UID 101. Keep the key private. |
| Build runs out of space | Inspect docker system df and project-specific volumes. Keep a verified backup and review ownership before cleanup. |

Keep troubleshooting output private. Do not paste tokens, patient fields, connection strings, dumps or full configuration output into issues.
