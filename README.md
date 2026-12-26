<p align="center">
  <img src="frontend/public/favicon.svg" width="64" alt="">
</p>

<h1 align="center">Coursoin</h1>

<p align="center">
  Hospital operations from patient registration to a paid invoice<br>
  <strong>Java 21 · Spring Boot · React · TypeScript · MySQL</strong>
</p>

<p align="center">
  <a href="#run-the-demo">Run the demo</a> ·
  <a href="#engineering-decisions">Engineering decisions</a> ·
  <a href="#verification">Verification</a> ·
  <a href="#operations">Operations</a>
</p>

Coursoin lets reception staff, clinicians and pharmacy staff work from the same outpatient record. A visit connects the appointment, clinical notes, lab results, prescription, stock movements and payments.

**Version 2.0.1** · Personal software and cloud engineering project by **Oussema Rahmouni**. Use synthetic data only.

![Coursoin staff dashboard with patient counts, appointments, pending lab requests and API health](docs/screenshots/dashboard.png)

[Sign in](docs/screenshots/login.png) · [Patient directory](docs/screenshots/patients.png) · [Schedule](docs/screenshots/appointments.png) · [Clinical record](docs/screenshots/clinical.png) · [Inventory](docs/screenshots/inventory.png) · [Mobile view](docs/screenshots/mobile.png)

## Run the demo

Use Linux with Git, Bash, OpenSSL, GNU date, curl, jq and Docker Compose 2.24.4 or later. Docker builds the frontend and backend, so the demo needs no local Java or Node installation.

```bash
git clone https://github.com/Oussema-gif/Coursoin.git
cd Coursoin
infrastructure/scripts/demo.sh
```

When the database checks pass, open [Coursoin on port 8181](http://127.0.0.1:8181). Sign in as `admin` with the value of `ADMIN_PASSWORD` in the generated `.env`. Keep that file private.

| Where to look | What to verify |
| --- | --- |
| **Patients** → **Smoke Patient** → **Clinical workspace** | Follow the encounter through vital signs, diagnosis, laboratory results and medication. |
| **Appointments** | Select today's UTC date for the consultation or seven days later for the scheduled follow-up. Check-in is available only on the scheduled UTC date. |
| **Inventory** → **Paracetamol 500 mg tablet** | The batch started with 12 units. Two simultaneous requests tried to dispense 10 units each. Only one succeeded, leaving 2. |
| **Invoices** → search for **Smoke** | A bank transfer of 20 USD and a cash payment of 30 USD settled a 50 USD invoice. Open the print view to check the balance. |

**Reset the demo.** Run the stop command printed by the script, then rerun it. Each run creates a separate Compose project and volume. Previous volumes remain on disk. If port 8181 is busy, use `DEMO_PORT=8182 infrastructure/scripts/demo.sh`.

<details>
<summary><strong>Start a development workspace without the sample visit</strong></summary>

From the same checkout, run the following commands instead of the demo script.

```bash
test -f .env || infrastructure/scripts/init-env.sh
docker compose up -d --build --wait
curl -fsS http://127.0.0.1:8180/health
```

Open [the development workspace](http://127.0.0.1:8180). A new volume contains reference departments and medicines. Set `WEB_PORT` in `.env` to change the port. Stop with `docker compose down`. Keep the original environment file when reusing an initialized volume.

</details>

## Engineering decisions

```mermaid
flowchart LR
    UI["React + TypeScript"] -->|HTTP| Web["Nginx"]
    Web -->|"/api/v1"| API["Spring Boot"]
    API -->|JPA| DB[("MySQL 8.4")]
    Grafana -. queries .-> Prometheus
    Prometheus -. scrapes Actuator .-> API
    DB -. logical dump .-> Backup["Private backup"]
    Backup -. optional upload .-> S3["Amazon S3"]
```

The API is a **modular monolith**. Keeping prescriptions, batches and the stock ledger in one database lets Spring commit a dispensing operation in one transaction. React Router loads pages on demand, and TanStack Query manages API data.

| Problem | Implementation |
| --- | --- |
| Two users book the same slot | [AppointmentService](backend/src/main/java/com/coursoin/hms/appointment/service/AppointmentService.java) locks the patient and doctor in a fixed order before checking overlapping visits. This also works when the calendar is empty. |
| Two requests dispense the same prescription | [PrescriptionService](backend/src/main/java/com/coursoin/hms/prescription/service/PrescriptionService.java) selects unexpired lots by earliest expiry. Version checks reject competing updates and roll back their stock movements. |
| A second payment arrives while the first is processing | [PaymentService](backend/src/main/java/com/coursoin/hms/billing/service/PaymentService.java) locks the invoice before checking its balance. It supports partial payments and rejects overpayment. |
| A session expires during a visit | An unauthenticated request returns 401 so the browser can renew the session. A permission denial returns 403. Login and refresh each allow 10 requests per client IP per minute by default. |
| A prescription references another visit | The patient and doctor must match the linked records. When both a clinical record and an appointment are supplied, they must refer to the same visit. |
| A user opens a restricted URL directly | Spring Security checks the account and enforces role permissions on the server. [RoleBoundaryTest](backend/src/test/java/com/coursoin/hms/RoleBoundaryTest.java) exercises denied requests for three roles. |

**Database compatibility.** New Compose installations use MySQL 8.4. Existing PostgreSQL installations keep their original Flyway history. Hibernate validates the schema at startup. Read the [upgrade guide](docs/DATABASE.md) before changing profiles or databases.

[Architecture and authentication](docs/ARCHITECTURE.md) · [Design trade-offs](docs/TECHNICAL_DECISIONS.md) · [Changelog](CHANGELOG.md)

## Verification

These are **local results for 2.0.1**. See [GitHub Actions](https://github.com/Oussema-gif/Coursoin/actions?query=branch%3Amain) for hosted runs.

| Check | Observed result |
| --- | --- |
| Java and database tests | 137 passed on MySQL 8.4 with Testcontainers and 137 passed in a separate PostgreSQL 17 run. |
| [API scenario](backend/scripts/e2e-smoke-test.sh) and [SQL assertions](infrastructure/scripts/verify-demo.sh) | 32 API checks and 6 database assertions passed. The concurrent dispensing run returned HTTP 200 and 409, with one dispensing movement in the ledger. |
| [Playwright](frontend/tests/workspace.spec.ts) | 3 Chromium scenarios passed, covering login errors, session renewal after a 401 and on reload, keyboard navigation, patient registration, booking conflicts and invoice lookup. |
| Operations | A clean Compose installation started successfully. A MySQL backup was restored into a separate schema. Terraform formatting and validation passed locally. |

For development checks, use Java 21, Maven, Docker and Node.js 22.

```bash
(cd backend && mvn -B verify)
(cd frontend && npm ci && npm run lint && npm run typecheck && npm run build)
```

The [full test guide](docs/CI_CD.md) creates an isolated database before the browser tests. The booking scenario expects the seeded appointment and creates another visit.

## Operations

**Monitoring.** From the development checkout, run `docker compose --profile monitoring up -d --wait`. Open [Grafana](http://127.0.0.1:3000) with `admin` and `GRAFANA_PASSWORD` from `.env`. The **Coursoin operations** dashboard shows request rates, p95 latency, errors, JVM memory, CPU, connection pool pressure and scrape availability. [Prometheus](http://127.0.0.1:9090) and Grafana bind to loopback.

**AWS.** The [Terraform configuration](infrastructure/terraform/main.tf) describes one EC2 host with encrypted EBS, restricted HTTPS and Session Manager access. Encrypted S3 backups are optional. Validation was local. No AWS infrastructure was deployed.

**Limits.** A single host is a failure domain. Audit history covers selected writes. Account creation uses the API, and some filters apply only to the current page. Refresh tokens are stored in the browser. Access controls, token storage, logging and disaster recovery need further review before any clinical use.

[Cloud deployment and costs](docs/CLOUD_DEPLOYMENT.md) · [Monitoring](docs/MONITORING.md) · [Backup and restore](docs/BACKUP_RESTORE.md) · [Troubleshooting](docs/TROUBLESHOOTING.md)
