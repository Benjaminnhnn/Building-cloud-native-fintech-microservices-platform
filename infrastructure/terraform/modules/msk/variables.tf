variable "name" { type = string }
variable "vpc_id" { type = string }
variable "private_subnet_ids" { type = list(string) }
variable "allowed_cidr_blocks" { type = list(string) }
variable "instance_type" { type = string }
variable "kafka_version" {
  description = "Phiên bản Kafka của MSK. Kiểm tra danh sách hỗ trợ: aws kafka list-kafka-versions"
  type        = string
  default     = "3.8.x"
}
variable "broker_volume_size" {
  type    = number
  default = 100
}
