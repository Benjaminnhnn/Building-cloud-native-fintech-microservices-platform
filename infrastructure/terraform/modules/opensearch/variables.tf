variable "name" { type = string }
variable "vpc_id" { type = string }
variable "private_subnet_ids" { type = list(string) }
variable "allowed_cidr_blocks" { type = list(string) }
variable "engine_version" {
  type    = string
  default = "OpenSearch_2.19"
}
variable "instance_type" { type = string }
variable "instance_count" {
  type    = number
  default = 3
}
variable "volume_size" {
  type    = number
  default = 50
}
variable "dedicated_master_count" {
  description = "0 = không dùng master riêng; production nên 3."
  type        = number
  default     = 0
}
variable "dedicated_master_type" {
  type    = string
  default = "m6g.large.search"
}
variable "allowed_iam_role_arns" {
  description = "IAM role được phép gọi domain bằng SigV4 (collector, jaeger, admin)."
  type        = list(string)
}
