variable "name" { type = string }
variable "vpc_id" { type = string }
variable "private_subnet_ids" { type = list(string) }
variable "allowed_cidr_blocks" { type = list(string) }
variable "node_type" { type = string }
variable "num_cache_clusters" {
  description = "Số node (1 primary + n-1 replica). >= 2 để bật Multi-AZ và tự failover."
  type        = number
  default     = 2
}
variable "auth_token" {
  type      = string
  sensitive = true
}
