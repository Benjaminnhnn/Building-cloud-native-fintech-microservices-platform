#!/usr/bin/env bash
set -euo pipefail

project_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$project_dir"

docker-compose up -d postgres redis kafka
docker-compose up -d user-service account-service transaction-service payment-service ledger-service notification-service

services=(user-service account-service transaction-service payment-service ledger-service notification-service)
for service in "${services[@]}"; do
  echo "Waiting for Flyway migrations in ${service}..."
  timeout 180 bash -c "until docker-compose ps '$service' | grep -q '(healthy)'; do sleep 3; done"
done
echo "All service migrations completed."
