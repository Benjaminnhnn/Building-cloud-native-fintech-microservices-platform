# Architecture Context and References

## Purpose

This document provides the operating context for the Cloud-Native Fintech Microservices Platform. It complements the [README](../README.md) with architectural responsibilities, event boundaries, and implementation references.

## System context

The platform is intended as a reference architecture for a regulated-style financial workflow, not as a licensed banking product. It demonstrates service boundaries, asynchronous processing, observability, deployment automation, and least-privilege deployment primitives.

```text
External client
      |
      v
API Gateway -- JWT validation, request IDs, rate limiting, circuit breaking
      |
      +--> User Service ----------- PostgreSQL / Redis
      +--> Account Service -------- PostgreSQL / Redis
      +--> Transaction Service ---- PostgreSQL / Redis
      +--> Payment Service -------- PostgreSQL
      +--> Ledger Service --------- PostgreSQL
      `--> Notification Service --- PostgreSQL

All application services <--> Kafka event bus
All application services ----> OTLP + JSON logs / OpenTelemetry Collector -> OpenSearch + Jaeger, Prometheus
```

## Service responsibilities

| Service | Responsibility | Primary state |
|---|---|---|
| API Gateway | Entry point, JWT validation, Redis rate limiting, routing, circuit breaking | Redis |
| User Service | Registration, authentication, roles, profiles, token revocation | `fintech_user` |
| Account Service | Account lifecycle, balances, balance history, default account creation | `fintech_account` |
| Transaction Service | Transaction lifecycle, idempotency, Saga orchestration | `fintech_transaction` |
| Payment Service | Payment execution through an adapter and payment status events | `fintech_payment` |
| Ledger Service | Immutable journals, debit/credit entries, reconciliation | `fintech_ledger` |
| Notification Service | Template-driven email, SMS, and push dispatch | `fintech_notification` |

Each service owns its schema/database boundary. Services communicate across boundaries using HTTP through the gateway or Kafka events; they must not read another service's tables directly.

## Event flow

| Topic | Publisher | Consumers | Intent |
|---|---|---|---|
| `user.created` | User Service | Account Service, Notification Service | Provision a default account and welcome the user |
| `user.updated` | User Service | Extensible | Publish user profile changes |
| `transaction.initiated` | Transaction Service | Payment Service | Begin payment processing |
| `payment.processed` | Payment Service | Transaction Service, Notification Service | Complete the transaction; optionally notify when routing data exists |
| `payment.failed` | Payment Service | Transaction Service | Mark the transaction as failed |
| `transaction.completed` | Transaction Service | Ledger Service, Notification Service | Create a balanced journal; optionally notify when routing data exists |
| `transaction.failed` | Transaction Service | Extensible | Publish the terminal failure state |

The ledger consumer uses the transaction reference ID as an idempotency boundary before creating debit and credit entries. Notification consumers deliberately skip payment or transaction events that lack a real `userId` and recipient, rather than generating placeholder identities.

## Security and operational boundaries

- Gateway and User Service validate signed JWT access tokens. Refresh tokens are rejected as bearer credentials.
- Logout writes a token blacklist record to Redis; the gateway and User Service reject revoked tokens.
- Kubernetes workloads use non-root containers, read-only root filesystems, resource limits, health probes, and NetworkPolicy templates.
- Sensitive runtime values belong in an external secret manager. Values in `.env.example` and `terraform.tfvars.example` are development placeholders only.
- Terraform creates infrastructure but does not apply it automatically; deployment requires approved cloud credentials and cost ownership.

## Repository references

- [Implementation plan and delivery status](../implementation_plan.md)
- [API Gateway configuration](../api-gateway/src/main/resources/application.yml)
- [Docker Compose topology](../docker-compose.yml)
- [Helm chart](../infrastructure/helm/fintech-service/Chart.yaml)
- [Terraform root module](../infrastructure/terraform/main.tf)
- [Prometheus alerts](../monitoring/prometheus/alerts.yml)
- [OpenSearch log lifecycle policy (ISM)](../observability/opensearch/ism-policy.json)
- [CI/CD workflow](../.github/workflows/ci-cd.yml)

## External references

- [Spring Boot Reference Documentation](https://docs.spring.io/spring-boot/docs/current/reference/html/)
- [Spring Cloud Gateway Reference](https://docs.spring.io/spring-cloud-gateway/reference/)
- [Apache Kafka Documentation](https://kafka.apache.org/documentation/)
- [OpenTelemetry Documentation](https://opentelemetry.io/docs/)
- [Prometheus Documentation](https://prometheus.io/docs/)
- [Kubernetes Documentation](https://kubernetes.io/docs/)
- [Helm Documentation](https://helm.sh/docs/)
- [Terraform AWS Provider Documentation](https://registry.terraform.io/providers/hashicorp/aws/latest/docs)
- [AWS EKS Best Practices](https://docs.aws.amazon.com/eks/latest/best-practices/)

## Production-readiness checklist

Before exposing the platform to real users, complete the following:

1. Replace local secrets and placeholder repository identifiers.
2. Configure a managed identity provider, ECR repositories, DNS, TLS certificates, and an approved secret-management integration.
3. Replace mock payment and notification adapters with provider implementations and contract/integration tests.
4. Establish audit, data retention, backup/restore, disaster-recovery, vulnerability-management, and incident-response procedures.
5. Complete threat modeling, penetration testing, compliance review, load testing, and operational sign-off.
