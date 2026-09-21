#!/usr/bin/env bash
set -euo pipefail

gateway_url="${GATEWAY_URL:-http://localhost:8080}"
email="e2e-$(date +%s)@fintech.local"
password="ChangeMe123!"

curl --fail --silent --show-error "$gateway_url/actuator/health" >/dev/null
registration_response=$(curl --fail --silent --show-error \
  -H 'Content-Type: application/json' \
  -d "{\"email\":\"$email\",\"password\":\"$password\",\"firstName\":\"E2E\",\"lastName\":\"User\"}" \
  "$gateway_url/api/v1/auth/register")

user_id=$(printf '%s' "$registration_response" | sed -n 's/.*"id":"\([^"]*\)".*/\1/p')
if [[ -z "$user_id" ]]; then
  echo "Registration did not return a user id" >&2
  exit 1
fi

login_response=$(curl --fail --silent --show-error \
  -H 'Content-Type: application/json' \
  -d "{\"email\":\"$email\",\"password\":\"$password\"}" \
  "$gateway_url/api/v1/auth/login")

access_token=$(printf '%s' "$login_response" | sed -n 's/.*"accessToken":"\([^"]*\)".*/\1/p')
if [[ -z "$access_token" ]]; then
  echo "Login did not return an access token" >&2
  exit 1
fi

curl --fail --silent --show-error \
  -H "Authorization: Bearer $access_token" \
  "$gateway_url/api/v1/users/$user_id" >/dev/null

echo "E2E smoke test passed."
