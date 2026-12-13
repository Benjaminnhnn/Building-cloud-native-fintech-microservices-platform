output "endpoint" { value = aws_opensearch_domain.this.endpoint }
output "dashboard_endpoint" { value = aws_opensearch_domain.this.dashboard_endpoint }
output "arn" { value = aws_opensearch_domain.this.arn }
output "domain_arn" {
  description = "ARN dựng sẵn từ tên domain, dùng được trước khi domain được tạo (tránh vòng phụ thuộc với IRSA)"
  value       = local.domain_arn
}
