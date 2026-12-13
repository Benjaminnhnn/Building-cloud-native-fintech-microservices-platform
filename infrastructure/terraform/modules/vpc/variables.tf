variable "name" { type = string }
variable "cidr_block" { type = string }
variable "availability_zones" { type = list(string) }
variable "single_nat_gateway" {
  description = "true = 1 NAT dùng chung (rẻ, cho dev). false = mỗi AZ một NAT (production)."
  type        = bool
  default     = false
}
