data "aws_availability_zones" "available" {
  state = "available"
}

data "aws_caller_identity" "current" {}

locals {
  name = "${var.project_name}-${var.environment}"
  azs  = slice(data.aws_availability_zones.available.names, 0, 3)

  # ServiceAccount của 7 service (chart tạo SA tên = fullnameOverride)
  app_service_accounts = [for s in var.services : "${var.app_namespace}:${s}"]
}

# ================================================================ Network
module "vpc" {
  source = "./modules/vpc"

  name               = local.name
  cidr_block         = var.vpc_cidr
  availability_zones = local.azs
  single_nat_gateway = var.single_nat_gateway
}

# ================================================================ EKS
module "eks" {
  source = "./modules/eks"

  name                 = local.name
  kubernetes_version   = var.kubernetes_version
  private_subnet_ids   = module.vpc.private_subnet_ids
  node_instance_types  = var.node_instance_types
  node_desired_size    = var.node_desired_size
  node_min_size        = var.node_min_size
  node_max_size        = var.node_max_size
  public_access_cidrs  = var.eks_public_access_cidrs
  admin_principal_arns = var.eks_admin_principal_arns
}

# ================================================================ Container registry
module "ecr" {
  source = "./modules/ecr"

  prefix       = var.project_name
  repositories = var.services
}

# ================================================================ Data stores
module "rds" {
  source = "./modules/rds"

  name                = local.name
  vpc_id              = module.vpc.vpc_id
  private_subnet_ids  = module.vpc.private_subnet_ids
  allowed_cidr_blocks = [var.vpc_cidr]
  instance_class      = var.rds_instance_class
  database_name       = "fintech"
  master_username     = var.database_username
  multi_az            = var.environment == "production"
}

module "msk" {
  source = "./modules/msk"

  name                = local.name
  vpc_id              = module.vpc.vpc_id
  private_subnet_ids  = module.vpc.private_subnet_ids
  allowed_cidr_blocks = [var.vpc_cidr]
  instance_type       = var.msk_instance_type
  kafka_version       = var.msk_kafka_version
}

# Token AUTH của Redis: sinh ngẫu nhiên, lưu vào Secrets Manager, không nằm trong tfvars
resource "random_password" "redis_auth" {
  length  = 48
  special = false
}

module "elasticache" {
  source = "./modules/elasticache"

  name                = local.name
  vpc_id              = module.vpc.vpc_id
  private_subnet_ids  = module.vpc.private_subnet_ids
  allowed_cidr_blocks = [var.vpc_cidr]
  node_type           = var.redis_node_type
  auth_token          = random_password.redis_auth.result
}

module "opensearch" {
  source = "./modules/opensearch"

  name                   = local.name
  vpc_id                 = module.vpc.vpc_id
  private_subnet_ids     = module.vpc.private_subnet_ids
  allowed_cidr_blocks    = [var.vpc_cidr]
  instance_type          = var.opensearch_instance_type
  instance_count         = var.opensearch_instance_count
  dedicated_master_count = var.opensearch_dedicated_master_count
  allowed_iam_role_arns  = concat([module.irsa_observability.role_arn], var.opensearch_admin_role_arns)
}

# ================================================================ Application secrets
resource "random_password" "jwt_secret" {
  length  = 64
  special = false
}

# External Secrets Operator đồng bộ secret này thành Secret "fintech-platform-secrets" trong namespace app.
# Thông tin DB lấy từ secret do RDS quản lý (module.rds.master_user_secret_arn).
resource "aws_secretsmanager_secret" "app" {
  name                    = "${local.name}/app"
  description             = "JWT và Redis AUTH cho các service fintech"
  recovery_window_in_days = var.environment == "production" ? 30 : 0
}

resource "aws_secretsmanager_secret_version" "app" {
  secret_id = aws_secretsmanager_secret.app.id
  secret_string = jsonencode({
    JWT_SECRET                 = random_password.jwt_secret.result
    REDIS_PASSWORD             = random_password.redis_auth.result
    SPRING_DATA_REDIS_PASSWORD = random_password.redis_auth.result
  })
}

# ================================================================ IRSA roles
locals {
  irsa_common = {
    oidc_provider_arn = module.eks.oidc_provider_arn
    oidc_issuer       = module.eks.oidc_issuer
  }
  msk_topic_arn = "${replace(module.msk.cluster_arn, ":cluster/", ":topic/")}/*"
  msk_group_arn = "${replace(module.msk.cluster_arn, ":cluster/", ":group/")}/*"
}

module "irsa_alb_controller" {
  source            = "./modules/irsa"
  name              = "${local.name}-aws-load-balancer-controller"
  oidc_provider_arn = local.irsa_common.oidc_provider_arn
  oidc_issuer       = local.irsa_common.oidc_issuer
  service_accounts  = ["kube-system:aws-load-balancer-controller"]
  policy_json       = file("${path.module}/modules/irsa/policies/aws-load-balancer-controller-v3.7.1.json")
}

module "irsa_external_secrets" {
  source            = "./modules/irsa"
  name              = "${local.name}-external-secrets"
  oidc_provider_arn = local.irsa_common.oidc_provider_arn
  oidc_issuer       = local.irsa_common.oidc_issuer
  service_accounts  = ["external-secrets:external-secrets"]
  policy_json = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect   = "Allow"
      Action   = ["secretsmanager:GetSecretValue", "secretsmanager:DescribeSecret"]
      Resource = [aws_secretsmanager_secret.app.arn, module.rds.master_user_secret_arn]
    }]
  })
}

# OTel Collector và Jaeger ghi/đọc Amazon OpenSearch bằng SigV4
module "irsa_observability" {
  source            = "./modules/irsa"
  name              = "${local.name}-observability"
  oidc_provider_arn = local.irsa_common.oidc_provider_arn
  oidc_issuer       = local.irsa_common.oidc_issuer
  service_accounts  = ["observability:otel-collector", "observability:jaeger"]
  policy_json = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect   = "Allow"
      Action   = ["es:ESHttpGet", "es:ESHttpHead", "es:ESHttpPost", "es:ESHttpPut", "es:ESHttpDelete", "es:ESHttpPatch"]
      Resource = "${module.opensearch.domain_arn}/*"
    }]
  })
}

# 7 service kết nối MSK bằng IAM auth
module "irsa_apps_msk" {
  source            = "./modules/irsa"
  name              = "${local.name}-apps-msk"
  oidc_provider_arn = local.irsa_common.oidc_provider_arn
  oidc_issuer       = local.irsa_common.oidc_issuer
  service_accounts  = local.app_service_accounts
  policy_json = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Effect   = "Allow"
        Action   = ["kafka-cluster:Connect", "kafka-cluster:DescribeCluster"]
        Resource = module.msk.cluster_arn
      },
      {
        Effect = "Allow"
        Action = [
          "kafka-cluster:CreateTopic", "kafka-cluster:DescribeTopic", "kafka-cluster:DescribeTopicDynamicConfiguration",
          "kafka-cluster:ReadData", "kafka-cluster:WriteData", "kafka-cluster:WriteDataIdempotently",
        ]
        Resource = local.msk_topic_arn
      },
      {
        Effect   = "Allow"
        Action   = ["kafka-cluster:AlterGroup", "kafka-cluster:DescribeGroup"]
        Resource = local.msk_group_arn
      },
    ]
  })
}
