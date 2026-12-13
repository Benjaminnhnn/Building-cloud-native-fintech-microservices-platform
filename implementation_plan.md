# K8s Fintech Microservice Platform — Implementation Plan

Tài liệu này là bản theo dõi thực thi của kế hoạch v2. Trạng thái “hoàn tất” nghĩa là mã/cấu hình đã có và qua validation local; không có nghĩa tài nguyên AWS đã được tạo.

## Trạng thái theo phase

| Phase | Phạm vi | Trạng thái | Bằng chứng/ghi chú |
|---|---|---|---|
| 1 | Maven multi-module, common-lib, Protobuf | Hoàn tất | Maven Wrapper; `proto-contracts` sinh Java/gRPC stubs từ 7 file proto |
| 2 | User + Account | Hoàn tất baseline | REST, JWT/refresh/logout blacklist, role authorization, Redis, Flyway, user event tạo account |
| 3 | Transaction + Payment + Ledger | Hoàn tất baseline | idempotency, payment mock adapter, Saga events, double-entry journal và reconciliation |
| 4 | Notification + Kafka integration | Hoàn tất baseline | user/payment/transaction consumers; email/SMS/push adapters dạng local/mock |
| 5 | Gateway + local compose | Hoàn tất | route 6 service, rate limit, circuit breaker, JWT, health checks, DB/Redis/Kafka |
| 6 | Logging + tracing (OpenTelemetry) | Hoàn tất local | JSON log → Docker fluentd driver → OTel Collector → OpenSearch data stream `fintech-logs`; OTLP trace → Collector → Jaeger v2 (storage OpenSearch); ISM 30/90 ngày cho log, 7 ngày cho trace; Dashboards liên kết traceId sang Jaeger |
| 7 | Prometheus + Grafana + tracing | Hoàn tất baseline | service/exporter scrape, provisioned dashboard, 5 nhóm alert, Micrometer OTLP + Jaeger |
| 8 | Kubernetes + Helm | Hoàn tất | generic chart, per-service values, probes, resources, HPA, PDB, ingress, ExternalSecret, ServiceMonitor, NetworkPolicy |
| 9 | Terraform + CI/CD | Hoàn tất về mã cấu hình | VPC/EKS IRSA/RDS/MSK/Redis/OpenSearch; test/build/Trivy/ECR/GitOps; Argo dev auto-sync |

## Cổng kiểm chứng

Các lệnh bắt buộc phải pass trước khi merge:

```bash
./mvnw clean verify
./mvnw checkstyle:check
./mvnw -DskipTests package spotbugs:check
docker-compose config --quiet
terraform -chdir=infrastructure/terraform fmt -check -recursive
terraform -chdir=infrastructure/terraform validate
```

Helm phải lint và render được với cả bảy values file. Ít nhất một Docker image phải build được từ root context; CI chịu trách nhiệm build và scan toàn bộ image.

## Giới hạn đã biết và phần phụ thuộc môi trường

- Protobuf và gRPC stubs đã được build thành artifact; các REST adapter là API đang được kiểm chứng chính. gRPC server adapter nghiệp vụ cho từng service là phần mở rộng, chưa phải đường production được công bố.
- Notification chỉ phát payment/transaction notification khi event có `userId` và `recipient`; không tạo danh tính giả khi thiếu dữ liệu định tuyến.
- Sender thanh toán và notification đang là adapter mock/local. Tích hợp PSP, SES, SNS và push provider cần credential/sandbox của nhà cung cấp.
- Terraform chưa được `apply` vì cần AWS account, domain, secret thật và quyết định chi phí. RDS tạo instance; các database logic cho từng service phải được bootstrap giống `scripts/init-db.sql` trước khi deploy workload.
- Argo CD còn placeholder repository URL; Helm values mẫu còn placeholder ECR cho đến khi workflow GitOps đầu tiên cập nhật.
- User-service đã smoke-test với PostgreSQL/Redis/Kafka thật (register, login, profile, refresh-token rejection và logout blacklist). Full gateway E2E vẫn cần đủ tài nguyên Docker và được chạy bằng `make e2e` sau `docker-compose up -d --build`.

Các mục trên là cổng triển khai bên ngoài, không được che bằng giá trị giả trong source control.
