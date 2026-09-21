variable "name" { type = string }
variable "vpc_id" { type = string }
variable "private_subnet_ids" { type = list(string) }
variable "allowed_cidr_blocks" { type = list(string) }
variable "instance_type" { type = string }
variable "master_user_name" { type = string }
variable "master_user_password" {
  type      = string
  sensitive = true
}
