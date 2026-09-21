#!/usr/bin/env bash
set -euo pipefail

gateway_url="${GATEWAY_URL:-http://localhost:8080}"
seed_email="${SEED_USER_EMAIL:-demo@fintech.local}"
seed_password="${SEED_USER_PASSWORD:-ChangeMe123!}"

payload=$(printf '{"email":"%s","password":"%s","firstName":"Demo","lastName":"User","phone":"0900000000"}' "$seed_email" "$seed_password")
status=$(curl -sS -o /tmp/fintech-seed-response.json -w '%{http_code}' \
  -H 'Content-Type: application/json' -d "$payload" "$gateway_url/api/v1/auth/register")

if [[ "$status" == "201" ]]; then
  echo "Seed user created: $seed_email"
elif [[ "$status" == "400" || "$status" == "409" || "$status" == "500" ]] && grep -qi 'already exists' /tmp/fintech-seed-response.json; then
  echo "Seed user already exists: $seed_email"
else
  echo "Seed failed with HTTP $status" >&2
  sed -n '1,40p' /tmp/fintech-seed-response.json >&2
  exit 1
fi
