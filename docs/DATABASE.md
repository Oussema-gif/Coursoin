# Database and upgrades

Compose selects MySQL 8.4 with the mysql profile and db/mysql. Existing PostgreSQL installations use db/migration without that profile. Flyway owns DDL and Hibernate validates mappings. PostgreSQL V1 through V10 retain their checksums. Never copy Flyway history between engines.

V1–V7 define identity, organization, patients, appointments, clinical records, laboratory, pharmacy, billing, notifications and audit. V8 adds query indexes. V9 seeds five departments and five medicines even in production. V10 adds payment actor references. V11 adds revision numbers for visits, prescriptions and batches. V12 revokes the disclosed demo refresh token by its stored digest. Review both dialects when adding migrations. MySQL DDL may commit partially. Inspect the schema and recovery copy before any repair.

## Session cleanup

Upgrade every existing installation. A prior commit included a demo login response. V12 targets that one refresh token. Existing copies of the repository still contain history. On affected installations also revoke any successor sessions for the demo user and rotate the JWT signing key before accepting traffic. Never reuse a public demo credential. Store response captures outside the repository.

## PostgreSQL upgrade

Development and local profiles now default to the PostgreSQL database `coursoin`. For an existing database, keep its name and set the JDBC URL explicitly. Back up the existing database and restore a staging copy. Set DATABASE_URL to its JDBC URL, DATABASE_USERNAME, DATABASE_PASSWORD, JWT_SECRET, SPRING_PROFILES_ACTIVE=production and CORS_ALLOWED_ORIGINS. Leave bootstrap disabled. Run the packaged jar with Java 21. Verify version 12 and test direct clients before switching traffic. Users must sign in again because the JWT issuer and storage keys changed. Moving data between engines requires separate ETL and reconciliation.

## Invariants

* READ COMMITTED and a fixed lock order serialize bookings even for an empty calendar. Touching intervals are allowed. Availability and date filters use UTC. Concurrent changes use optimistic versions.
* Dispensing consumes positive active unexpired lots by earliest expiry. Version conflicts abort stock, ledger and audit writes together. A manual adjustment is a distinct operation each time. Inspect the ledger before retrying a timeout.
* Payment recording locks the invoice and refuses overpayment. Voiding locks payment and invoice. Decimal columns store amounts. Visit references on prescriptions and invoices must belong to the patient.
* Patient search applies before pagination and excludes deleted records. Substring search may scan rows. Invoice and prescription pages load child rows in batches.
* Payment, inventory and prescription audit rows omit clinical text. This is a partial history accessible through SQL.

```sql
SELECT version, success FROM flyway_schema_history ORDER BY installed_rank;
SELECT action, COUNT(*) FROM audit_log GROUP BY action;
SELECT id FROM inventory_batch WHERE quantity_on_hand < 0;
SELECT id FROM invoice WHERE balance_amount <> total_amount - paid_amount;
```
