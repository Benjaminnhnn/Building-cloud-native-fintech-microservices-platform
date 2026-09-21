#!/usr/bin/env bash
set -euo pipefail

project_dir="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$project_dir"

if [[ ! -f .env ]]; then
  cp .env.example .env
  echo "Created .env from .env.example; review secrets before shared use."
fi

./mvnw clean verify
docker-compose up -d --build
echo "Platform started. Gateway: http://localhost:8080"
