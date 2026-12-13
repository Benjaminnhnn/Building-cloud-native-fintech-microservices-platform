variable "aws_region" {
  type    = string
  default = "us-east-1"
}
variable "project_name" {
  type    = string
  default = "fintech-platform"
}
variable "environment" {
  type    = string
  default = "dev"
  validation {
    condition     = contains(["dev", "staging", "production"], var.environment)
    error_message = "environment phải là dev, staging hoặc production."
  }
}
variable "vpc_cidr" {
  type    = string
  default = "10.20.0.0/16"
}
variable "single_nat_gateway" {
  description = "true chỉ dùng cho dev để tiết kiệm; production để false (NAT mỗi AZ)."
  type        = bool
  default     = false
}

# ---------------------------------------------------------------- EKS
variable "kubernetes_version" {
  type    = string
  default = "1.34"
}
variable "eks_public_access_cidrs" {
  description = "IP được gọi EKS API qua Internet (ví dụ IP văn phòng/nhà, dạng x.x.x.x/32). Rỗng = chỉ private."
  type        = list(string)
}
variable "eks_admin_principal_arns" {
  description = "IAM role/user ARN có quyền cluster-admin (người vận hành, role CI)."
  type        = list(string)
  default     = []
}
variable "node_instance_types" {
  type    = list(string)
  default = ["m6i.large"]
}
variable "node_desired_size" {
  type    = number
  default = 3
}
variable "node_min_size" {
  type    = number
  default = 2
}
variable "node_max_size" {
  type    = number
  default = 8
}

# ---------------------------------------------------------------- Data
variable "rds_instance_class" {
  type    = string
  default = "db.t4g.medium"
}
variable "database_username" {
  type    = string
  default = "fintech_admin"
}
variable "msk_instance_type" {
  type    = string
  default = "kafka.m5.large"
}
variable "msk_kafka_version" {
  type    = string
  default = "3.8.x"
}
variable "redis_node_type" {
  type    = string
  default = "cache.t4g.small"
}
variable "opensearch_instance_type" {
  type    = string
  default = "t3.small.search"
}
variable "opensearch_instance_count" {
  type    = number
  default = 3
}
variable "opensearch_dedicated_master_count" {
  type    = number
  default = 0
}
variable "opensearch_admin_role_arns" {
  description = "IAM role của người vận hành được gọi OpenSearch (SigV4), ngoài collector và Jaeger."
  type        = list(string)
  default     = []
}

# ---------------------------------------------------------------- Workload
variable "app_namespace" {
  type    = string
  default = "fintech"
}
variable "services" {
  description = "Tên 7 service: dùng cho ECR repository và ServiceAccount (fullnameOverride của chart)."
  type        = list(string)
  default = [
    "api-gateway", "user-service", "account-service", "transaction-service",
    "payment-service", "ledger-service", "notification-service",
  ]
}
