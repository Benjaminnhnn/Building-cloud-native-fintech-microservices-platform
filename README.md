# Cloud-Native Fintech Microservices Platform

A reference implementation of a fintech platform built with Java 21, Spring Boot 3, Apache Kafka, PostgreSQL, and Redis. It includes a complete local development stack, Kubernetes deployment assets, AWS infrastructure modules, and a GitOps-oriented CI/CD workflow.

## Overview

The platform separates identity, accounts, transaction orchestration, payments, ledgering, and notifications into independently deployable services. Transactions use an idempotency key and Kafka-based Saga flow. A completed transaction produces a balanced debit/credit journal entry in the ledger.

```text
Client -> API Gateway :8080
              |-- User Service         :8081
              |-- Account Service      :8082
              |-- Transaction Service  :8083 --> Kafka --> Payment Service :8084
              |-- Ledger Service       :8085
              `-- Notification Service :8086

PostgreSQL | Redis | Kafka | Prometheus/Grafana | OpenTelemetry Collector | OpenSearch | Jaeger
```

Read the [architecture context and references](docs/context-and-references.md) for service responsibilities, event ownership, operational boundaries, and source material.

## Features

- JWT access and refresh tokens, role-based authorization, token revocation, and Redis-backed gateway rate limiting.
- User registration, default account provisioning, account balance operations, transaction idempotency, payment processing, and double-entry ledgering.
- Kafka events for user, transaction, payment, and notification workflows.
- OpenAPI endpoints, Protobuf contracts, and generated Java/gRPC stubs.
- Docker Compose with PostgreSQL, Redis, Kafka, Prometheus, Grafana, OpenTelemetry Collector, OpenSearch, and Jaeger.
- Structured JSON logs, distributed tracing, metrics exporters, dashboard provisioning, and alert rules.
- Generic Helm chart with probes, resource limits, HPA, PDB, ingress, ExternalSecret, ServiceMonitor, and NetworkPolicy templates.
- Terraform modules for AWS VPC, EKS with IRSA, RDS, MSK, ElastiCache, and OpenSearch.

## Prerequisites

- Java 21
- Docker Engine and Docker Compose
- At least 8 GB of available memory for the full local stack
- Terraform 1.6+ and Helm 3.15+ for infrastructure validation or deployment

## Quick start

```bash
cp .env.example .env
./mvnw clean verify
docker-compose up -d --build
./scripts/e2e-test.sh
```

Alternatively, run the setup script:

```bash
./scripts/setup.sh
```

If port `6379` is already occupied, set `REDIS_EXTERNAL_PORT=6380` in `.env`. Services inside the Compose network continue to use `redis:6379`.

### Local endpoints

| Component | URL |
|---|---|
| API Gateway | http://localhost:8080 |
| User Service OpenAPI | http://localhost:8081/swagger-ui.html |
| Account Service OpenAPI | http://localhost:8082/swagger-ui.html |
| Transaction Service OpenAPI | http://localhost:8083/swagger-ui.html |
| Payment Service OpenAPI | http://localhost:8084/swagger-ui.html |
| Ledger Service OpenAPI | http://localhost:8085/swagger-ui.html |
| Notification Service OpenAPI | http://localhost:8086/swagger-ui.html |
| Prometheus | http://localhost:9090 |
| Grafana | http://localhost:3000 |
| Jaeger | http://localhost:16686 |
| OpenSearch Dashboards | http://localhost:5601 |
| OpenSearch | http://localhost:9200 |

The default local Grafana credentials are `admin` / `admin`. Change them in `.env` before sharing an environment.

## Development workflow

```bash
make build             # Build all modules without tests
make test              # Run the Maven verification lifecycle
make proto-gen         # Generate Java and gRPC stubs from proto/
make lint              # Run Checkstyle
make static-analysis   # Run SpotBugs at High threshold
make docker-build      # Build all service images
make migrate           # Wait for Flyway migrations to finish
make seed              # Create a demo user through the gateway
make e2e               # Run the gateway smoke test
make docker-down       # Stop the stack and preserve volumes
make docker-reset      # Stop the stack and remove local volumes
```

## Configuration and security

Start from [.env.example](.env.example). Do not commit `.env`, Terraform variable files containing secrets, private keys, or cloud credentials.

- Use a unique `JWT_SECRET` with at least 32 bytes in every non-local environment.
- Store database, Redis, OpenSearch, and external-provider credentials in AWS Secrets Manager or an equivalent secret store.
- Configure `AWS_DEPLOY_ROLE_ARN` for GitHub Actions OIDC before enabling image publication.
- Replace the placeholder Git repository URL in `ci-cd/argocd/applicationsets.yaml` before enabling Argo CD.

## Observability

- Prometheus scrapes the gateway, all services, Kafka exporter, PostgreSQL exporter, and Redis exporter.
- Grafana provisions a platform overview dashboard automatically.
- Alert rules cover service availability, HTTP 5xx rate, P99 latency, pod restarts, and Kafka consumer lag.
- One OpenTelemetry Collector pipeline for logs and traces; one OpenSearch for storage. See [docs/observability.md](docs/observability.md).
- Applications emit JSON logs to stdout. The Docker `fluentd` logging driver forwards them to the collector, which parses them and writes the `fintech-logs` data stream in OpenSearch.
- Micrometer tracing exports OTLP traces to the collector, which forwards them to Jaeger v2. Jaeger stores traces in OpenSearch. Local sampling defaults to 100% and is configurable with `TRACING_SAMPLING_PROBABILITY`.
- Every log line carries `traceId`; in OpenSearch Dashboards the field links straight to the trace in Jaeger.
- OpenSearch ISM: logs roll over daily, become read-only after 30 days and are deleted after 90 days; traces are deleted after 7 days.

## Deployment

### AWS infrastructure

Terraform modules live in `infrastructure/terraform`.

```bash
cd infrastructure/terraform
cp environments/dev/terraform.tfvars.example environments/dev/terraform.tfvars
# Supply real secret values through your approved secret-management process.
terraform init
terraform plan -var-file=environments/dev/terraform.tfvars
terraform apply -var-file=environments/dev/terraform.tfvars
```

Terraform creates a three-AZ VPC, EKS managed node group with IRSA, RDS PostgreSQL, MSK, ElastiCache Redis, and OpenSearch. Bootstrap the logical service databases before deploying workloads, using `scripts/init-db.sql` as the local reference.

### Helm

```bash
helm lint infrastructure/helm/fintech-service \
  -f infrastructure/helm/values/user-service.yaml

helm template user-service infrastructure/helm/fintech-service \
  -f infrastructure/helm/values/user-service.yaml
```

### CI/CD and GitOps

The GitHub Actions workflow validates code and infrastructure, builds images, runs Trivy, publishes to ECR, and commits immutable image tags to Helm values. Argo CD automatically syncs development and leaves staging/production promotion manual. See [CI/CD setup notes](ci-cd/github-actions/README.md).

## Validation

```bash
./mvnw clean verify
./mvnw checkstyle:check
./mvnw -DskipTests package spotbugs:check
docker-compose config --quiet
terraform -chdir=infrastructure/terraform fmt -check -recursive
terraform -chdir=infrastructure/terraform validate
```

## Repository layout

```text
api-gateway/                Spring Cloud Gateway, JWT, rate limiting, circuit breaker
services/                   Shared library, protobuf contracts, and six microservices
proto/                      Protobuf API contracts
infrastructure/helm/        Generic Helm chart and service-specific values
infrastructure/terraform/   AWS modules and environment examples
monitoring/                 Prometheus configuration and Grafana provisioning
observability/              OpenTelemetry Collector, Jaeger v2, and OpenSearch ISM/template assets
ci-cd/                      Argo CD definitions and CI/CD documentation
scripts/                    Setup, migration, seed, and smoke-test scripts
```

## Documentation

- [Implementation plan and delivery status](implementation_plan.md)
- [Architecture context and references](docs/context-and-references.md)
- [Observability: OpenTelemetry, OpenSearch, Jaeger](docs/observability.md)
- [GitHub Actions setup](ci-cd/github-actions/README.md)

## Known limitations

- Generated gRPC contracts are available, but REST is the currently supported production API surface; service-specific gRPC handlers remain an extension.
- Payment and notification senders are mock/local adapters. Integrating a payment service provider, SES, SNS, or a push provider requires external credentials and sandbox approval.
- Terraform and Argo CD assets are intentionally not applied from this repository without a real AWS account, DNS/domain decision, ECR repositories, and approved secrets.
