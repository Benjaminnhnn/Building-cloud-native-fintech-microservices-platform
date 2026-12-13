variable "name" { type = string }
variable "kubernetes_version" { type = string }
variable "private_subnet_ids" { type = list(string) }
variable "node_instance_types" { type = list(string) }
variable "node_desired_size" { type = number }
variable "node_min_size" { type = number }
variable "node_max_size" { type = number }
variable "node_disk_size" {
  type    = number
  default = 50
}
variable "public_access_cidrs" {
  description = "CIDR được gọi API server qua Internet. Danh sách rỗng = chỉ truy cập private (qua VPN/bastion)."
  type        = list(string)
}
variable "admin_principal_arns" {
  description = "IAM role/user ARN được cấp quyền cluster-admin qua EKS access entry."
  type        = list(string)
  default     = []
}
variable "control_plane_log_retention_days" {
  type    = number
  default = 90
}
