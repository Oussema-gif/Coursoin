# Changelog

## 2.0.1 · 27 December 2026

* Made Coursoin the default checkout and aligned database defaults, package versions and setup instructions.
* Added targeted demo session revocation for both database engines. Read the [upgrade notes](docs/DATABASE.md) before starting an existing installation.
* Separated missing authentication from permission denial and added per-client login and refresh limits.
* Restricted queue admission to the scheduled UTC date and validated prescription links against the patient, doctor and visit.
* Updated Testcontainers for recent Docker engines and expanded the API and browser checks.

## 2.0.0

* Introduced the Coursoin identity, staff dashboard, responsive navigation, patient search across pages, appointment date filtering and printable invoices.
* Added MySQL migrations alongside the PostgreSQL history. Added concurrency controls, prescription and billing reference checks and selected audit events.
* Checked JWT issuer and account availability. Unified browser refresh handling and connected logout to revocation.
* Added multi-stage containers, development and HTTPS stacks, optional Prometheus and Grafana, and Terraform for an EC2 demonstration.
* Added Docker-backed transaction tests, synthetic workflow and SQL checks, browser tests and CI.

Existing installations should back up, set explicit database and JWT configuration, review [migration notes](docs/DATABASE.md) and plan a new login. The HTTP API retains the /api/v1 prefix.
