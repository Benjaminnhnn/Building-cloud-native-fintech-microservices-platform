output "vpc_id" { value = module.vpc.vpc_id }
output "eks_cluster_name" { value = module.eks.cluster_name }
output "eks_oidc_provider_arn" { value = module.eks.oidc_provider_arn }
output "eks_cluster_endpoint" {
  value     = module.eks.cluster_endpoint
  sensitive = true
}
output "rds_endpoint" { value = module.rds.endpoint }
output "msk_bootstrap_brokers_tls" { value = module.msk.bootstrap_brokers_tls }
output "redis_primary_endpoint" { value = module.elasticache.primary_endpoint }
output "opensearch_endpoint" { value = module.opensearch.endpoint }
