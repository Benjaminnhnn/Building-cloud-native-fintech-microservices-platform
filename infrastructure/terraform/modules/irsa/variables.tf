variable "name" { type = string }
variable "oidc_provider_arn" { type = string }
variable "oidc_issuer" {
  description = "Issuer URL không có https://"
  type        = string
}
variable "service_accounts" {
  description = "Danh sách \"namespace:serviceaccount\" được assume role này"
  type        = list(string)
}
variable "policy_json" {
  type    = string
  default = null
}
variable "managed_policy_arns" {
  type    = list(string)
  default = []
}
