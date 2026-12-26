#!/usr/bin/env bash

set -euo pipefail
: "${ADMIN_PASSWORD:?Set ADMIN_PASSWORD for the local demo}"
EXPIRY=$(date -u -d "+30 days" +%F)
DOCTOR_PASSWORD=$(openssl rand -hex 18)

BASE_URL="http://127.0.0.1:${WEB_PORT:-8180}/api/v1"

PASS=0
FAIL=0

log_ok() {
  echo "✓ $1"
  PASS=$((PASS + 1))
}

log_fail() {
  echo "✗ $1"
  echo "  HTTP: $2"
  echo "  Response:"
  echo "$3" | jq . 2>/dev/null || echo "$3"
  FAIL=$((FAIL + 1))
}

require_json_id() {
  local name="$1"
  local response="$2"

  local id
  id="$(echo "$response" | jq -r '.data.id // empty')"

  if [[ -z "$id" ]]; then
    exec >&2
    echo "✗ $name did not return data.id"
    echo "$response" | jq . 2>/dev/null || echo "$response"
    exit 1
  fi

  echo "$id"
}

request() {
  local method="$1"
  local url="$2"
  local body="${3:-}"

  if [[ -n "$body" ]]; then
    curl -sS \
      -X "$method" \
      "$BASE_URL$url" \
      -H "Authorization: Bearer $TOKEN" \
      -H "Content-Type: application/json" \
      -d "$body" \
      -w $'\n%{http_code}'
  else
    curl -sS \
      -X "$method" \
      "$BASE_URL$url" \
      -H "Authorization: Bearer $TOKEN" \
      -w $'\n%{http_code}'
  fi
}

echo
echo "======================================================"
echo "              Coursoin E2E SMOKE TEST"
echo "======================================================"
echo

# ------------------------------------------------------
# 1. LOGIN
# ------------------------------------------------------

LOGIN_RESPONSE="$(curl -sS \
  -X POST "$BASE_URL/auth/login" \
  -H "Content-Type: application/json" \
  -d "$(jq -nc --arg pw "$ADMIN_PASSWORD" '{usernameOrEmail:"admin",password:$pw}')")"
TOKEN="$(echo "$LOGIN_RESPONSE" | jq -r '.tokens.accessToken // empty')"

if [[ -z "$TOKEN" ]]; then
  echo "✗ Authentication failed"
  echo "$LOGIN_RESPONSE" | jq . 2>/dev/null || echo "$LOGIN_RESPONSE"
  exit 1
fi

log_ok "Authentication"


# ------------------------------------------------------
# 2. CREATE DOCTOR USER ACCOUNT
# ------------------------------------------------------

STAMP="$(date +%s)"

DOCTOR_USERNAME="smoketest_doctor_${STAMP}"
DOCTOR_EMAIL="smoketest.doctor.${STAMP}@example.invalid"

USER_RESPONSE="$(curl -sS \
  -X POST "$BASE_URL/users" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{
    \"username\": \"$DOCTOR_USERNAME\",
    \"displayName\": \"Smoke Test Doctor\",
    \"email\": \"$DOCTOR_EMAIL\",
    \"password\": \"$DOCTOR_PASSWORD\",
    \"role\": \"DOCTOR\"
  }")"

DOCTOR_USER_ID="$(require_json_id "Doctor user account" "$USER_RESPONSE")"

log_ok "Create doctor user account → ID $DOCTOR_USER_ID"


# ------------------------------------------------------
# 3. CREATE PATIENT
# ------------------------------------------------------

PATIENT_MRN="SMOKE-${STAMP}"

PATIENT_RESPONSE="$(curl -sS \
  -X POST "$BASE_URL/patients" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{
    \"medicalRecordNumber\": \"$PATIENT_MRN\",
    \"firstName\": \"Smoke\",
    \"lastName\": \"Patient\",
    \"dateOfBirth\": \"1995-05-15\",
    \"sex\": \"OTHER\",
    \"email\": \"smoke.patient.${STAMP}@example.invalid\",
    \"phoneNumber\": \"+21670000000\",
    \"addressLine1\": \"Coursoin Test Street\",
    \"city\": \"Monastir\",
    \"state\": \"Monastir\",
    \"postalCode\": \"5000\",
    \"country\": \"Tunisia\",
    \"emergencyContactName\": \"Smoke Contact\",
    \"emergencyContactPhone\": \"+21671111111\",
    \"bloodGroup\": \"O+\",
    \"allergies\": \"None\"
  }")"

PATIENT_ID="$(require_json_id "Patient" "$PATIENT_RESPONSE")"

log_ok "Create patient → ID $PATIENT_ID"


# ------------------------------------------------------
# 4. CREATE DOCTOR
# ------------------------------------------------------

DOCTOR_REG="SMOKE-DOC-${STAMP}"

DOCTOR_RESPONSE="$(curl -sS \
  -X POST "$BASE_URL/doctors" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{
    \"userAccountId\": $DOCTOR_USER_ID,
    \"departmentId\": 1,
    \"professionalRegistrationNumber\": \"$DOCTOR_REG\",
    \"firstName\": \"Smoke\",
    \"lastName\": \"Doctor\",
    \"specialty\": \"General Medicine\",
    \"phoneNumber\": \"+21672222222\",
    \"email\": \"$DOCTOR_EMAIL\",
    \"consultationDurationMinutes\": 30
  }")"

DOCTOR_ID="$(require_json_id "Doctor" "$DOCTOR_RESPONSE")"

log_ok "Create doctor → ID $DOCTOR_ID"


# ------------------------------------------------------
# 5. CREATE DOCTOR AVAILABILITY
# Leave time for booking before the UTC date changes.
# ------------------------------------------------------

now=$(date +%s)
if (( now % 86400 >= 86220 )); then
  sleep "$((86401 - now % 86400))"
  now=$(date +%s)
fi
DAY=$(date -u -d "@$now" +%F)
WEEKDAY=$(date -u -d "@$now" +%u)
START=$(date -u -d "@$((now+60))" +%FT%TZ)
END=$(date -u -d "@$((now+120))" +%FT%TZ)
NEXT=$(date -u -d "$DAY +7 days" +%F)
AVAILABILITY_RESPONSE="$(curl -sS \
  -X POST "$BASE_URL/doctor-availability" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{
    \"doctorId\": $DOCTOR_ID,
    \"dayOfWeek\": $WEEKDAY,
    \"startTime\": \"00:00:00\",
    \"endTime\": \"23:59:59\",
    \"effectiveFrom\": \"${DAY}\",
    \"effectiveUntil\": null
  }")"

AVAILABILITY_ID="$(require_json_id "Doctor availability" "$AVAILABILITY_RESPONSE")"

log_ok "Create doctor availability → ID $AVAILABILITY_ID"


# ------------------------------------------------------
# 6. CREATE APPOINTMENT
# Same-day consultation
# ------------------------------------------------------

APPOINTMENT_RESPONSE="$(curl -sS \
  -X POST "$BASE_URL/appointments" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{
    \"patientId\": $PATIENT_ID,
    \"doctorId\": $DOCTOR_ID,
    \"departmentId\": 1,
    \"scheduledStartAt\": \"$START\",
    \"scheduledEndAt\": \"$END\",
    \"reason\": \"Smoke test consultation\",
    \"schedulingNotes\": \"Automated Coursoin E2E test\"
  }")"

APPOINTMENT_ID="$(require_json_id "Appointment" "$APPOINTMENT_RESPONSE")"

log_ok "Create appointment → ID $APPOINTMENT_ID"
expect_status() {
  local expected=$1 actual
  shift
  actual=$(request "$@" | tail -1)
  [[ "$actual" == "$expected" ]] || { echo "$2 expected $expected, received $actual"; exit 1; }
  log_ok "$2 returned $actual"
}
TOKEN="" expect_status 401 GET /patients
future=$(jq -nc --argjson patient "$PATIENT_ID" --argjson doctor "$DOCTOR_ID" --arg day "$NEXT" \
  '{patientId:$patient,doctorId:$doctor,departmentId:1,scheduledStartAt:($day+"T10:00:00Z"),scheduledEndAt:($day+"T10:30:00Z"),reason:"Scheduled follow-up"}')
future_id=$(request POST /appointments "$future" | sed '$d' | jq -er .data.id)
expect_status 409 PATCH "/appointments/$future_id/check-in"
expect_status 409 POST /appointments "$future"


# ------------------------------------------------------
# 7. CHECK APPOINTMENT
# ------------------------------------------------------

CHECKIN_RESPONSE="$(request \
  PATCH \
  "/appointments/$APPOINTMENT_ID/check-in")"

CHECKIN_CODE="$(echo "$CHECKIN_RESPONSE" | tail -n1)"
CHECKIN_BODY="$(echo "$CHECKIN_RESPONSE" | sed '$d')"

if [[ "$CHECKIN_CODE" == "200" ]]; then
  log_ok "Appointment check-in"
else
  log_fail "Appointment check-in" "$CHECKIN_CODE" "$CHECKIN_BODY"
fi


# ------------------------------------------------------
# 8. CREATE MEDICAL RECORD
# ------------------------------------------------------

MEDICAL_RECORD_RESPONSE="$(curl -sS \
  -X POST "$BASE_URL/medical-records" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{
    \"patientId\": $PATIENT_ID,
    \"doctorId\": $DOCTOR_ID,
    \"appointmentId\": $APPOINTMENT_ID,
    \"encounterAt\": \"$(date -u -d "1 minute ago" +%FT%TZ)\",
    \"symptoms\": \"Automated smoke-test symptoms\",
    \"clinicalNotes\": \"Automated Coursoin end-to-end medical record test.\"
  }")"

MEDICAL_RECORD_ID="$(require_json_id "Medical record" "$MEDICAL_RECORD_RESPONSE")"

log_ok "Create medical record → ID $MEDICAL_RECORD_ID"


# ------------------------------------------------------
# 9. CREATE VITAL SIGNS
# ------------------------------------------------------

VITAL_RESPONSE="$(curl -sS \
  -X POST "$BASE_URL/vital-signs" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{
    \"medicalRecordId\": $MEDICAL_RECORD_ID,
    \"recordedAt\": \"$(date -u -d "1 minute ago" +%FT%TZ)\",
    \"temperatureCelsius\": 36.8,
    \"systolicBp\": 120,
    \"diastolicBp\": 80,
    \"heartRate\": 72,
    \"respiratoryRate\": 16,
    \"oxygenSaturation\": 98,
    \"weightKg\": 72.5,
    \"heightCm\": 178
  }")"

VITAL_ID="$(require_json_id "Vital signs" "$VITAL_RESPONSE")"

log_ok "Create vital signs → ID $VITAL_ID"


# ------------------------------------------------------
# 10. CREATE PRIMARY DIAGNOSIS
# ------------------------------------------------------

DIAGNOSIS_RESPONSE="$(curl -sS \
  -X POST "$BASE_URL/diagnoses" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{
    \"medicalRecordId\": $MEDICAL_RECORD_ID,
    \"codeSystem\": \"ICD-10\",
    \"diagnosisCode\": \"Z00.00\",
    \"description\": \"Routine medical examination\",
    \"diagnosisType\": \"PRIMARY\",
    \"primary\": true
  }")"

DIAGNOSIS_ID="$(require_json_id "Diagnosis" "$DIAGNOSIS_RESPONSE")"

log_ok "Create primary diagnosis → ID $DIAGNOSIS_ID"


# ------------------------------------------------------
# 11. CREATE LABORATORY REQUEST
# ------------------------------------------------------

LAB_RESPONSE="$(curl -sS \
  -X POST "$BASE_URL/laboratory-requests" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{
    \"patientId\": $PATIENT_ID,
    \"orderingDoctorId\": $DOCTOR_ID,
    \"appointmentId\": $APPOINTMENT_ID,
    \"medicalRecordId\": $MEDICAL_RECORD_ID,
    \"priority\": \"ROUTINE\",
    \"clinicalNotes\": \"Automated laboratory smoke test\",
    \"items\": [
      {
        \"testCode\": \"CBC\",
        \"testName\": \"Complete Blood Count\",
        \"sortOrder\": 1
      }
    ]
  }")"

LAB_ID="$(require_json_id "Laboratory request" "$LAB_RESPONSE")"
LAB_ITEM_ID="$(echo "$LAB_RESPONSE" | jq -r '.data.items[0].id // empty')"

log_ok "Create laboratory request → ID $LAB_ID"


# ------------------------------------------------------
# 12. CREATE LABORATORY RESULT
# ------------------------------------------------------

if [[ -n "$LAB_ITEM_ID" ]]; then

  RESULT_RESPONSE="$(curl -sS \
    -X POST "$BASE_URL/laboratory-results" \
    -H "Authorization: Bearer $TOKEN" \
    -H "Content-Type: application/json" \
    -d "{
      \"laboratoryRequestItemId\": $LAB_ITEM_ID,
      \"resultValue\": 13.2,
      \"resultText\": \"Normal\",
      \"unit\": \"g/dL\",
      \"referenceRange\": \"12.0-16.0\",
      \"interpretation\": \"Within reference range\"
    }")"

  RESULT_ID="$(require_json_id "Laboratory result" "$RESULT_RESPONSE")"

  log_ok "Create laboratory result → ID $RESULT_ID"

else
  echo "✗ Laboratory request did not return an item ID"
  FAIL=$((FAIL + 1))
fi


# ------------------------------------------------------
# 13. CREATE PRESCRIPTION
# Medicine ID 1 exists in the current seed data
# ------------------------------------------------------

PRESCRIPTION_RESPONSE="$(curl -sS \
  -X POST "$BASE_URL/prescriptions" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{
    \"patientId\": $PATIENT_ID,
    \"doctorId\": $DOCTOR_ID,
    \"appointmentId\": $APPOINTMENT_ID,
    \"medicalRecordId\": $MEDICAL_RECORD_ID,
    \"expiresAt\": \"${EXPIRY}T00:00:00Z\",
    \"notes\": \"Automated smoke-test prescription\",
    \"items\": [
      {
        \"medicineId\": 1,
        \"dosage\": \"500 mg\",
        \"route\": \"ORAL\",
        \"frequency\": \"TWICE_DAILY\",
        \"durationDays\": 5,
        \"quantityPrescribed\": 10,
        \"instructions\": \"Take after meals\"
      }
    ]
  }")"

PRESCRIPTION_ID="$(require_json_id "Prescription" "$PRESCRIPTION_RESPONSE")"

log_ok "Create prescription → ID $PRESCRIPTION_ID"


# ------------------------------------------------------
# 14. CREATE INVOICE
# ------------------------------------------------------

INVOICE_RESPONSE="$(curl -sS \
  -X POST "$BASE_URL/invoices" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{
    \"patientId\": $PATIENT_ID,
    \"appointmentId\": $APPOINTMENT_ID,
    \"currencyCode\": \"USD\",
    \"dueDate\": \"${EXPIRY}\",
    \"lines\": [
      {
        \"lineNumber\": 1,
        \"itemType\": \"CONSULTATION\",
        \"description\": \"Smoke-test medical consultation\",
        \"quantity\": 1,
        \"unitPrice\": 50,
        \"discountAmount\": 0,
        \"taxAmount\": 0
      }
    ]
  }")"

INVOICE_ID="$(require_json_id "Invoice" "$INVOICE_RESPONSE")"

log_ok "Create invoice → ID $INVOICE_ID"


# ------------------------------------------------------
# 15. ISSUE INVOICE
# ------------------------------------------------------

ISSUE_RESPONSE="$(request \
  POST \
  "/invoices/$INVOICE_ID/issue")"

ISSUE_CODE="$(echo "$ISSUE_RESPONSE" | tail -n1)"
ISSUE_BODY="$(echo "$ISSUE_RESPONSE" | sed '$d')"

if [[ "$ISSUE_CODE" == "200" ]]; then
  log_ok "Issue invoice"
else
  log_fail "Issue invoice" "$ISSUE_CODE" "$ISSUE_BODY"
fi


# ------------------------------------------------------
# 16. RECORD PAYMENT
# ------------------------------------------------------

PAYMENT_RESPONSE="$(curl -sS \
  -X POST "$BASE_URL/payments" \
  -H "Authorization: Bearer $TOKEN" \
  -H "Content-Type: application/json" \
  -d "{
    \"invoiceId\": $INVOICE_ID,
    \"amount\": 20,
    \"paymentMethod\": \"BANK_TRANSFER\",
    \"paymentReference\": \"SMOKE-$STAMP\"
  }")"

PAYMENT_ID="$(require_json_id "Payment" "$PAYMENT_RESPONSE")"

log_ok "Record payment → ID $PAYMENT_ID"


# ------------------------------------------------------
partial=$(request GET "/invoices/$INVOICE_ID" | sed '$d')
jq -e '.data.status == "PARTIALLY_PAID" and .data.balanceAmount == 30' <<<"$partial" >/dev/null
log_ok "Bank transfer left the expected balance"
payment=$(jq -nc --argjson invoice "$INVOICE_ID" '{invoiceId:$invoice, amount:30, paymentMethod:"CASH"}')
settlement=$(request POST /payments "$payment" | sed '$d')
require_json_id Settlement "$settlement" >/dev/null
expect_status 400 POST /payments "$payment"
expect_status 200 GET "/prescriptions/patient/$PATIENT_ID"
expect_status 200 GET "/invoices/patient/$PATIENT_ID"

# 17. VERIFY CREATED RESOURCES
# ------------------------------------------------------

VERIFY_PATIENT="$(request GET "/patients/$PATIENT_ID")"
VERIFY_PATIENT_CODE="$(echo "$VERIFY_PATIENT" | tail -n1)"

if [[ "$VERIFY_PATIENT_CODE" == "200" ]]; then
  log_ok "Verify patient"
else
  log_fail "Verify patient" "$VERIFY_PATIENT_CODE" "$(echo "$VERIFY_PATIENT" | sed '$d')"
fi


VERIFY_DOCTOR="$(request GET "/doctors/$DOCTOR_ID")"
VERIFY_DOCTOR_CODE="$(echo "$VERIFY_DOCTOR" | tail -n1)"

if [[ "$VERIFY_DOCTOR_CODE" == "200" ]]; then
  log_ok "Verify doctor"
else
  log_fail "Verify doctor" "$VERIFY_DOCTOR_CODE" "$(echo "$VERIFY_DOCTOR" | sed '$d')"
fi


VERIFY_APPOINTMENT="$(request GET "/appointments/$APPOINTMENT_ID")"
VERIFY_APPOINTMENT_CODE="$(echo "$VERIFY_APPOINTMENT" | tail -n1)"

if [[ "$VERIFY_APPOINTMENT_CODE" == "200" ]]; then
  log_ok "Verify appointment"
else
  log_fail "Verify appointment" "$VERIFY_APPOINTMENT_CODE" "$(echo "$VERIFY_APPOINTMENT" | sed '$d')"
fi


VERIFY_RECORD="$(request GET "/medical-records/$MEDICAL_RECORD_ID")"
VERIFY_RECORD_CODE="$(echo "$VERIFY_RECORD" | tail -n1)"

if [[ "$VERIFY_RECORD_CODE" == "200" ]]; then
  log_ok "Verify medical record"
else
  log_fail "Verify medical record" "$VERIFY_RECORD_CODE" "$(echo "$VERIFY_RECORD" | sed '$d')"
fi


VERIFY_INVOICE="$(request GET "/invoices/$INVOICE_ID")"
VERIFY_INVOICE_CODE="$(echo "$VERIFY_INVOICE" | tail -n1)"

if [[ "$VERIFY_INVOICE_CODE" == "200" ]]; then
  log_ok "Verify invoice"
else
  log_fail "Verify invoice" "$VERIFY_INVOICE_CODE" "$(echo "$VERIFY_INVOICE" | sed '$d')"
fi


# ------------------------------------------------------
# Verify stock, atomic dispensing and role boundaries
batch=$(request POST /inventory-batches "$(jq -nc --arg lot "DEMO-$STAMP" --arg expiry "$EXPIRY"   '{medicineId:1,quantity:12,unitCost:1,lotNumber:$lot,expiryDate:$expiry}')" | sed '$d')
batch_id=$(require_json_id Batch "$batch")
expect_status 400 POST "/inventory-batches/$batch_id/adjust" '{"quantityDelta":-13,"reason":"Overdraw"}'
# Concurrent attempts must yield one commit and one rejection.
results=$(mktemp -d)
trap 'rm -f "$results/1" "$results/2"; rmdir "$results"' EXIT
for i in 1 2; do
  request POST "/prescriptions/$PRESCRIPTION_ID/dispense" | tail -1 >"$results/$i" &
done
wait
codes=$(sort "$results/1" "$results/2" | xargs)
[[ $codes == "200 400" || $codes == "200 409" ]] || { echo "Dispense statuses: $codes"; exit 1; }
log_ok "Concurrent dispense: $codes"
expect_status 400 POST "/prescriptions/$PRESCRIPTION_ID/dispense"
doctor_token=$(request POST /auth/login "$(jq -nc --arg user "$DOCTOR_USERNAME" --arg pw "$DOCTOR_PASSWORD"   '{usernameOrEmail:$user,password:$pw}')" | sed '$d' | jq -er .tokens.accessToken)
TOKEN="$doctor_token" expect_status 403 GET "/invoices/$INVOICE_ID"
# SUMMARY
# ------------------------------------------------------

echo
echo "======================================================"
echo "                  TEST SUMMARY"
echo "======================================================"
echo "Passed: $PASS"
echo "Failed: $FAIL"
echo

echo "Created resources:"
echo "  User account : $DOCTOR_USER_ID"
echo "  Patient      : $PATIENT_ID"
echo "  Doctor       : $DOCTOR_ID"
echo "  Availability : $AVAILABILITY_ID"
echo "  Appointment  : $APPOINTMENT_ID"
echo "  Record       : $MEDICAL_RECORD_ID"
echo "  Vital signs  : $VITAL_ID"
echo "  Diagnosis    : $DIAGNOSIS_ID"
echo "  Lab request  : $LAB_ID"
echo "  Lab result   : ${RESULT_ID:-N/A}"
echo "  Prescription : $PRESCRIPTION_ID"
echo "  Invoice      : $INVOICE_ID"
echo "  Payment      : $PAYMENT_ID"

echo

if [[ "$FAIL" -eq 0 ]]; then
  echo "🎉 Coursoin E2E SMOKE TEST PASSED"
  exit 0
else
  echo "❌ Coursoin E2E SMOKE TEST FAILED"
  exit 1
fi
