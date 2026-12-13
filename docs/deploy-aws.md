# Triển khai lên AWS (production, us-east-1)

Tài liệu này theo dõi việc đưa hệ thống lên AWS theo thiết kế production. Mỗi phần tương ứng một PR; phần chưa làm được đánh dấu rõ.

| Phần | Nội dung | Trạng thái |
|---|---|---|
| **1. Terraform nền tảng** | State S3, VPC, EKS, ECR, RDS, MSK, ElastiCache, OpenSearch, IRSA, Secrets Manager | Code xong, `validate` pass. Chưa `plan`/`apply` (cần tài khoản AWS) |
| 2. App tương thích AWS | Kafka IAM auth (MSK), Redis TLS (ElastiCache), cấu hình qua biến môi trường | Chưa làm |
| 3. Add-on trên EKS | AWS Load Balancer Controller, External Secrets, OTel Collector + Jaeger → Amazon OpenSearch, ArgoCD, Job tạo database | Chưa làm |
| 4. CI/CD | Jenkins push ECR, ArgoCD trên EKS | Chưa làm |
| 5. Apply | Cảnh báo ngân sách, checklist, `apply`, kiểm thử, `destroy` | Chưa làm |

---

## 1. Terraform nền tảng

### Kiến trúc

```
us-east-1, VPC 10.20.0.0/16, 3 AZ
├── public subnet × 3   ── ALB (do AWS Load Balancer Controller tạo), NAT Gateway × 3
└── private subnet × 3  ── EKS node group (AL2023), RDS, MSK, ElastiCache, OpenSearch
                          mỗi subnet đi Internet qua NAT cùng AZ
```

| Thành phần | Cấu hình production | Ghi chú bảo mật |
|---|---|---|
| EKS 1.34 | 6 × m6i.xlarge (min 3, max 20), AL2023, disk 50 GB | Secret mã hóa KMS (xoay key), log control-plane → CloudWatch 90 ngày, access entry thay cho `aws-auth`, endpoint public giới hạn theo IP, node vào bằng SSM (không SSH key) |
| ECR | 7 repository `fintech-platform/<service>` | Tag immutable, scan on push, mã hóa KMS, giữ 30 image |
| RDS PostgreSQL 16 | db.r6g.large Multi-AZ, gp3 50→500 GB | **Mật khẩu do RDS quản lý trong Secrets Manager**, backup 14 ngày, deletion protection, log → CloudWatch |
| MSK | 3 broker kafka.m5.large, Kafka 3.8.x | **Chỉ IAM auth** qua TLS (cổng 9098), không có mật khẩu; log broker → CloudWatch |
| ElastiCache Redis 7.1 | 1 shard: primary + replica (r7g.large), Multi-AZ, tự failover | TLS + AUTH token sinh ngẫu nhiên |
| Amazon OpenSearch 2.19 | 3 × r6g.large.search + 3 dedicated master | Chỉ trong VPC, HTTPS TLS 1.2, mã hóa at-rest/node-to-node, **truy cập bằng IAM (SigV4)** |
| Secrets Manager | `fintech-platform-production/app` | `JWT_SECRET`, `REDIS_PASSWORD` sinh ngẫu nhiên; External Secrets đồng bộ vào cluster |

**IRSA (IAM role cho ServiceAccount):**

| Role | ServiceAccount | Quyền |
|---|---|---|
| `…-aws-load-balancer-controller` | `kube-system:aws-load-balancer-controller` | Policy chính thức v3.7.1 (`modules/irsa/policies/`) |
| `…-external-secrets` | `external-secrets:external-secrets` | Đọc đúng 2 secret: app và master user RDS |
| `…-observability` | `observability:otel-collector`, `observability:jaeger` | `es:ESHttp*` trên domain OpenSearch |
| `…-apps-msk` | `fintech:<7 service>` | `kafka-cluster:*` cần thiết trên cluster, topic, group |

### Chi phí ước tính (on-demand, us-east-1, chạy liên tục)

| Hạng mục | ~USD/tháng |
|---|---|
| EKS control plane | 73 |
| Node 6 × m6i.xlarge | 840 |
| ElastiCache 2 × r7g.large | 320 |
| MSK 3 × kafka.m5.large + 300 GB | 490 |
| RDS db.r6g.large Multi-AZ | 400 |
| OpenSearch 3 × r6g.large + 3 master m6g.large + EBS | 750 |
| NAT × 3, ALB, CloudWatch, KMS, Secrets Manager | 180 |
| **Tổng** | **~3.000** (khoảng 4 USD/giờ) |

Số liệu làm tròn từ bảng giá công khai, chưa gồm data transfer. Kiểm tra lại bằng AWS Pricing Calculator trước khi apply. Với mục đích học/demo: **apply → kiểm thử → destroy trong ngày**.

### Chuẩn bị

1. Tài khoản AWS và một IAM role/user có quyền tạo các tài nguyên trên (khuyên dùng role admin riêng, đăng nhập bằng `aws sso login` hoặc `aws configure`).
2. Cài `terraform` ≥ 1.10, `aws` CLI v2, `kubectl`, `helm`.
3. **Bật cảnh báo ngân sách** trước khi apply (AWS Budgets, ví dụ cảnh báo ở 100 USD).

### Các bước

```bash
cd infrastructure/terraform

# 1. Bucket lưu state (một lần)
ACCOUNT_ID=$(aws sts get-caller-identity --query Account --output text)
terraform -chdir=bootstrap init
terraform -chdir=bootstrap apply -var state_bucket_name=fintech-platform-tfstate-$ACCOUNT_ID

# 2. Cấu hình môi trường
cp environments/production/backend.hcl.example     environments/production/backend.hcl
cp environments/production/terraform.tfvars.example environments/production/terraform.tfvars
#    sửa bucket trong backend.hcl; sửa IP, ARN admin trong terraform.tfvars
#    (backend.hcl và *.tfvars đã nằm trong .gitignore)

# 3. Init, plan
terraform init -backend-config=environments/production/backend.hcl
terraform plan -var-file=environments/production/terraform.tfvars -out=prod.tfplan

# 4. Apply (chỉ khi đã xem plan và chấp nhận chi phí). Mất khoảng 30–45 phút (OpenSearch, MSK lâu nhất)
terraform apply prod.tfplan

# 5. Kết nối cluster
$(terraform output -raw kubeconfig_command)
kubectl get nodes
```

**Destroy:** `terraform destroy -var-file=environments/production/terraform.tfvars`. Ở production, RDS có `deletion_protection`; tắt nó trước (đặt `environment` khác hoặc sửa thuộc tính) rồi mới destroy được. Bucket state có `prevent_destroy`, xóa tay nếu thật sự không dùng nữa.

### Kiểm chứng đã làm

- `terraform fmt -check -recursive` và `terraform validate` pass (AWS provider 6.75.0), cả thư mục gốc lẫn `bootstrap/`.
- Lock file có checksum cho `linux_amd64`, `darwin_arm64`, `darwin_amd64`.
- **Chưa chạy `plan`/`apply`**: cần credential AWS. Những lỗi chỉ lộ ra khi gọi API (ví dụ phiên bản `3.8.x` của MSK, `OpenSearch_2.19`, EKS `1.34` có còn được hỗ trợ ở thời điểm apply) sẽ được kiểm tra ở bước `plan`/`apply`: `aws kafka list-kafka-versions`, `aws opensearch list-versions`, `aws eks describe-cluster-versions`.

### Hạn chế đã biết (xử lý ở các phần sau)

- App chưa dùng được MSK (IAM auth) và ElastiCache (TLS): phần 2.
- OpenSearch chưa bật fine-grained access control; phân quyền đang ở mức IAM role trên toàn domain. Có thể bật FGAC với IAM master role ở bước hoàn thiện.
- 6 database logic trên RDS cần một Job khởi tạo: phần 3.
- Chưa có Cluster Autoscaler/Karpenter: node group cố định theo `desired_size`.
