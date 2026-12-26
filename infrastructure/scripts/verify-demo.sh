#!/usr/bin/env bash
# Only for a fresh development database after one successful smoke run.
set -euo pipefail
actual=$(docker compose exec -T db sh -c 'MYSQL_PWD="$MYSQL_PASSWORD" mysql -N -ucoursoin coursoin' <<'SQL'
SELECT
 (SELECT COUNT(*) FROM patient) = 1,
 (SELECT COUNT(*) FROM appointment WHERE status = 'SCHEDULED' AND check_in_at IS NULL) = 1 AND (SELECT COUNT(*) FROM appointment) = 2,
 (SELECT COUNT(*) FROM inventory_batch WHERE quantity_on_hand = 2) = 1,
 (SELECT COUNT(*) FROM stock_movement WHERE movement_type = 'DISPENSE') = 1,
 (SELECT COUNT(*) FROM invoice WHERE status = 'PAID' AND balance_amount = 0) = 1,
 (SELECT COUNT(*) FROM audit_log WHERE action = 'PRESCRIPTION_DISPENSED') = 1;
SQL
)
[[ "$actual" == $'1\t1\t1\t1\t1\t1' ]] || { echo "Unexpected database state: $actual"; exit 1; }
echo "Patient, appointment, stock, ledger, invoice and audit checks passed."
