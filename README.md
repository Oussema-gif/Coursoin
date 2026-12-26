<img src="frontend/public/favicon.svg" width="52" alt="Coursoin logo">

# Coursoin

Coursoin is a hospital operations application by **Oussema Rahmouni**. It follows an outpatient visit from registration and scheduling through clinical records, laboratory work, pharmacy stock and payment. This personal engineering project uses synthetic data only.

![Dashboard showing aggregate counts from the demonstration database](docs/screenshots/dashboard.png)

[Sign in](docs/screenshots/login.png) · [Patients](docs/screenshots/patients.png) · [Clinical record](docs/screenshots/clinical.png) · [Appointments](docs/screenshots/appointments.png) · [Inventory](docs/screenshots/inventory.png) · [Mobile](docs/screenshots/mobile.png)

## Start locally

Use Docker Engine with Compose 2.24.4 or later, Bash and OpenSSL. Start in the checkout root. The generator creates a private .env and refuses to overwrite an existing one.

```bash
test -f .env || infrastructure/scripts/init-env.sh
docker compose up -d --build --wait
```

Open [Coursoin](http://127.0.0.1:8180) and use **admin** with ADMIN_PASSWORD from your local .env. Keep this file private. Adjust WEB_PORT if needed. MySQL uses a named volume. Stop with `docker compose down`. Keep the environment file when reusing that volume.

### Synthetic demonstration and reset

On Linux with GNU date, curl and jq, run the following from the repository root.

```bash
infrastructure/scripts/demo.sh
```

This launches a separate development project on [port 8181](http://127.0.0.1:8181), creates a doctor, a patient and a visit, records the clinical workflow, settles an invoice and tests concurrent dispensing. Use the same generated admin password. Open Patients → Smoke Patient → Clinical workspace, or find Smoke in Invoices. The date of the visit is next Monday in UTC.

To reset, stop the demo using the command printed by the script and run the script again. It creates a new project and volume each time. No database is erased. Old volumes consume disk space. Set DEMO_PORT to use a different free port. Use only on a local development host.

## Architecture

```mermaid
flowchart LR
  Browser[React and TypeScript] --> N[Nginx]
  N --> S[Spring Boot modular monolith]
  S --> M[(MySQL 8.4)]
  P[Prometheus] -->|Actuator| S
  G[Grafana] --> P
  M -. logical dump .-> B[Private backup]
  B -. optional .-> O[S3]
```

Java 21, Spring Boot 3.4.5, Spring Security, JPA, Flyway and Maven power the API. The browser uses React 19, TypeScript, Vite, React Router and TanStack Query. PostgreSQL installations have their own migration history. See [architecture](docs/ARCHITECTURE.md), [database](docs/DATABASE.md) and [decisions](docs/TECHNICAL_DECISIONS.md).

* Reception can search the whole patient registry, manage doctors and availability, and filter appointments by UTC date.
* Clinical staff can record vitals, diagnoses, laboratory requests and results, and manage prescriptions.
* Stock movements retain a batch history. Dispensing checks expiry and available quantities. Billing supports partial payments, reversals and printable invoices.
* Notifications, role-specific navigation, server-side permissions and selected audit records support staff workflows.

## Verification

Run `(cd backend && mvn verify)` with Java 21 and Docker. Run `(cd frontend && npm ci && npm run lint && npm run build)` with Node 22. The [test guide](docs/CI_CD.md) covers Playwright, database assertions and Terraform.

Local checks for 2.0.0 included a clean Compose startup, 134 passing Java tests on MySQL and a separate run on PostgreSQL 17, 30 API checks, six database assertions and three Chromium scenarios. Two concurrent attempts to dispense one prescription produced one successful response and one conflict. SQL confirmed one dispensing movement. A local backup was restored to a separate schema. These results describe local runs.

## Operations and limitations

[Terraform and AWS](docs/CLOUD_DEPLOYMENT.md) describe a configurable EC2 host, encrypted EBS, restricted HTTPS, Session Manager and optional S3 uploads. Terraform was validated locally. No live cloud deployment was performed. [Monitoring](docs/MONITORING.md), [backup and recovery](docs/BACKUP_RESTORE.md), [troubleshooting](docs/TROUBLESHOOTING.md) and [release notes](CHANGELOG.md) cover operations.

The application is intended for synthetic demonstrations. A single host is a failure domain. The dashboard reports aggregates and the audit history covers selected writes. User creation is API-based. Some directory filters operate on the current page. Local storage of refresh tokens, access boundaries, dependency maintenance, logging and recovery require review before any real clinical use.
