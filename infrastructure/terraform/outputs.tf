output "aws_account_id" { value = data.aws_caller_identity.current.account_id }
output "vpc_id" { value = module.vpc.vpc_id }
output "nat_public_ips" { value = module.vpc.nat_public_ips }

output "eks_cluster_name" { value = module.eks.cluster_name }
output "eks_cluster_endpoint" { value = module.eks.cluster_endpoint }
output "eks_oidc_provider_arn" { value = module.eks.oidc_provider_arn }
output "kubeconfig_command" {
  value = "aws eks update-kubeconfig --region ${var.aws_region} --name ${module.eks.cluster_name}"
}

output "ecr_repository_urls" { value = module.ecr.repository_urls }

output "rds_endpoint" { value = module.rds.endpoint }
output "rds_master_user_secret_arn" { value = module.rds.master_user_secret_arn }
output "msk_bootstrap_brokers_sasl_iam" { value = module.msk.bootstrap_brokers_sasl_iam }
output "redis_primary_endpoint" { value = module.elasticache.primary_endpoint }
output "opensearch_endpoint" { value = module.opensearch.endpoint }
output "app_secret_arn" { value = aws_secretsmanager_secret.app.arn }

output "irsa_role_arns" {
  description = "Gắn vào annotation eks.amazonaws.com/role-arn của ServiceAccount tương ứng"
  value = {
    aws_load_balancer_controller = module.irsa_alb_controller.role_arn
    external_secrets             = module.irsa_external_secrets.role_arn
    observability                = module.irsa_observability.role_arn
    apps_msk                     = module.irsa_apps_msk.role_arn
  }
}
