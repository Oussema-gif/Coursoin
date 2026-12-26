<p align="center">
  <img src="https://raw.githubusercontent.com/Oussema-gif/Coursoin/19b7e933fad26344af345f6289ab745ab42360d3/frontend/public/favicon.svg" width="64" alt="">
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

> **[Browse the Coursoin 2.0.0 source](https://github.com/Oussema-gif/Coursoin/tree/feature/coursoin-v2)** on `feature/coursoin-v2`. The default branch still contains the earlier application. The clone command below selects the correct branch.

Coursoin lets reception staff, clinicians and pharmacy staff work from the same outpatient record. A visit connects the appointment, clinical notes, lab results, prescription, stock movements and payments.

**Version 2.0.0** · Personal software and cloud engineering project by **Oussema Rahmouni**. Use synthetic data only.

![Coursoin staff dashboard with patient counts, appointments, pending lab requests and API health](https://raw.githubusercontent.com/Oussema-gif/Coursoin/19b7e933fad26344af345f6289ab745ab42360d3/docs/screenshots/dashboard.png)

[Sign in](https://raw.githubusercontent.com/Oussema-gif/Coursoin/19b7e933fad26344af345f6289ab745ab42360d3/docs/screenshots/login.png) · [Patient directory](https://raw.githubusercontent.com/Oussema-gif/Coursoin/19b7e933fad26344af345f6289ab745ab42360d3/docs/screenshots/patients.png) · [Schedule](https://raw.githubusercontent.com/Oussema-gif/Coursoin/19b7e933fad26344af345f6289ab745ab42360d3/docs/screenshots/appointments.png) · [Clinical record](https://raw.githubusercontent.com/Oussema-gif/Coursoin/19b7e933fad26344af345f6289ab745ab42360d3/docs/screenshots/clinical.png) · [Inventory](https://raw.githubusercontent.com/Oussema-gif/Coursoin/19b7e933fad26344af345f6289ab745ab42360d3/docs/screenshots/inventory.png) · [Mobile view](https://raw.githubusercontent.com/Oussema-gif/Coursoin/19b7e933fad26344af345f6289ab745ab42360d3/docs/screenshots/mobile.png)

## Run the demo

Use Linux with Git, Bash, OpenSSL, GNU date, curl, jq and Docker Compose 2.24.4 or later. Docker builds the frontend and backend, so the demo needs no local Java or Node installation.

```bash
git clone --branch feature/coursoin-v2 https://github.com/Oussema-gif/Coursoin.git
cd Coursoin
infrastructure/scripts/demo.sh
```

When the database checks pass, open [Coursoin on port 8181](http://127.0.0.1:8181). Sign in as `admin` with the value of `ADMIN_PASSWORD` in the generated `.env`. Keep that file private.

| Where to look | What to verify |
| --- | --- |
| **Patients** → **Smoke Patient** → **Clinical workspace** | Follow the encounter through vital signs, diagnosis, laboratory results and medication. |
| **Appointments** | Filter by next Monday in UTC. The visit is scheduled then, so it will not appear in today's count. |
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
| Two users book the same slot | [AppointmentService](https://github.com/Oussema-gif/Coursoin/blob/19b7e933fad26344af345f6289ab745ab42360d3/backend/src/main/java/com/coursoin/hms/appointment/service/AppointmentService.java) locks the patient and doctor in a fixed order before checking overlapping visits. This also works when the calendar is empty. |
| Two requests dispense the same prescription | [PrescriptionService](https://github.com/Oussema-gif/Coursoin/blob/19b7e933fad26344af345f6289ab745ab42360d3/backend/src/main/java/com/coursoin/hms/prescription/service/PrescriptionService.java) selects unexpired lots by earliest expiry. Version checks reject competing updates and roll back their stock movements. |
| A second payment arrives while the first is processing | [PaymentService](https://github.com/Oussema-gif/Coursoin/blob/19b7e933fad26344af345f6289ab745ab42360d3/backend/src/main/java/com/coursoin/hms/billing/service/PaymentService.java) locks the invoice before checking its balance. It supports partial payments and rejects overpayment. |
| A user opens a restricted URL directly | Spring Security checks the account and enforces role permissions on the server. [RoleBoundaryTest](https://github.com/Oussema-gif/Coursoin/blob/19b7e933fad26344af345f6289ab745ab42360d3/backend/src/test/java/com/coursoin/hms/RoleBoundaryTest.java) exercises denied requests for three roles. |

**Database compatibility.** New Compose installations use MySQL 8.4. Existing PostgreSQL installations keep their original Flyway history. Hibernate validates the schema at startup. Read the [upgrade guide](https://github.com/Oussema-gif/Coursoin/blob/19b7e933fad26344af345f6289ab745ab42360d3/docs/DATABASE.md) before changing profiles or databases.

[Architecture and authentication](https://github.com/Oussema-gif/Coursoin/blob/19b7e933fad26344af345f6289ab745ab42360d3/docs/ARCHITECTURE.md) · [Design trade-offs](https://github.com/Oussema-gif/Coursoin/blob/19b7e933fad26344af345f6289ab745ab42360d3/docs/TECHNICAL_DECISIONS.md) · [Changelog](https://github.com/Oussema-gif/Coursoin/blob/19b7e933fad26344af345f6289ab745ab42360d3/CHANGELOG.md)

## Verification

These are **local results for 2.0.0**. See [GitHub Actions](https://github.com/Oussema-gif/Coursoin/actions?query=branch%3Afeature%2Fcoursoin-v2) for hosted runs.

| Check | Observed result |
| --- | --- |
| Java and database tests | 134 passed on MySQL 8.4 with Testcontainers and 134 passed in a separate PostgreSQL 17 run. |
| [API scenario](https://github.com/Oussema-gif/Coursoin/blob/19b7e933fad26344af345f6289ab745ab42360d3/backend/scripts/e2e-smoke-test.sh) and [SQL assertions](https://github.com/Oussema-gif/Coursoin/blob/19b7e933fad26344af345f6289ab745ab42360d3/infrastructure/scripts/verify-demo.sh) | 30 API checks and 6 database assertions passed. The concurrent dispensing run returned HTTP 200 and 409, with one dispensing movement in the ledger. |
| [Playwright](https://github.com/Oussema-gif/Coursoin/blob/19b7e933fad26344af345f6289ab745ab42360d3/frontend/tests/workspace.spec.ts) | 3 Chromium scenarios passed, covering login errors, session renewal, keyboard navigation, patient registration, booking conflicts and invoice lookup. |
| Operations | A clean Compose installation started successfully. A MySQL backup was restored into a separate schema. Terraform formatting and validation passed locally. |

For development checks, use Java 21, Maven, Docker and Node.js 22.

```bash
(cd backend && mvn -B verify)
(cd frontend && npm ci && npm run lint && npm run typecheck && npm run build)
```

The [full test guide](https://github.com/Oussema-gif/Coursoin/blob/19b7e933fad26344af345f6289ab745ab42360d3/docs/CI_CD.md) creates an isolated database before the browser tests. The booking scenario expects the seeded appointment and creates another visit.

## Operations

**Monitoring.** From the development checkout, run `docker compose --profile monitoring up -d --wait`. Open [Grafana](http://127.0.0.1:3000) with `admin` and `GRAFANA_PASSWORD` from `.env`. The **Coursoin operations** dashboard shows request rates, p95 latency, errors, JVM memory, CPU, connection pool pressure and scrape availability. [Prometheus](http://127.0.0.1:9090) and Grafana bind to loopback.

**AWS.** The [Terraform configuration](https://github.com/Oussema-gif/Coursoin/blob/19b7e933fad26344af345f6289ab745ab42360d3/infrastructure/terraform/main.tf) describes one EC2 host with encrypted EBS, restricted HTTPS and Session Manager access. Encrypted S3 backups are optional. Validation was local. No AWS infrastructure was deployed.

**Limits.** A single host is a failure domain. Audit history covers selected writes. Account creation uses the API, and some filters apply only to the current page. Refresh tokens are stored in the browser. Access controls, token storage, logging and disaster recovery need further review before any clinical use.

[Cloud deployment and costs](https://github.com/Oussema-gif/Coursoin/blob/19b7e933fad26344af345f6289ab745ab42360d3/docs/CLOUD_DEPLOYMENT.md) · [Monitoring](https://github.com/Oussema-gif/Coursoin/blob/19b7e933fad26344af345f6289ab745ab42360d3/docs/MONITORING.md) · [Backup and restore](https://github.com/Oussema-gif/Coursoin/blob/19b7e933fad26344af345f6289ab745ab42360d3/docs/BACKUP_RESTORE.md) · [Troubleshooting](https://github.com/Oussema-gif/Coursoin/blob/19b7e933fad26344af345f6289ab745ab42360d3/docs/TROUBLESHOOTING.md)
