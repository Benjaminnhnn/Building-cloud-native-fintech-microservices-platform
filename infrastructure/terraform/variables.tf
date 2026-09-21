variable "aws_region" {
  type        = string
  description = "AWS region for all resources"
  default     = "ap-southeast-1"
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
    error_message = "environment must be dev, staging, or production"
  }
}

variable "vpc_cidr" {
  type    = string
  default = "10.20.0.0/16"
}
variable "kubernetes_version" {
  type    = string
  default = "1.30"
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
variable "rds_instance_class" {
  type    = string
  default = "db.t4g.medium"
}
variable "msk_instance_type" {
  type    = string
  default = "kafka.m5.large"
}
variable "redis_node_type" {
  type    = string
  default = "cache.t4g.small"
}
variable "opensearch_instance_type" {
  type    = string
  default = "t3.small.search"
}
variable "database_username" {
  type    = string
  default = "fintech_admin"
}
variable "database_password" {
  type      = string
  sensitive = true
}
variable "redis_auth_token" {
  type      = string
  sensitive = true
}
variable "opensearch_master_username" {
  type    = string
  default = "fintech_admin"
}
variable "opensearch_master_password" {
  type      = string
  sensitive = true
}
