# Chạy MỘT LẦN trước khi dùng thư mục gốc: tạo bucket S3 lưu Terraform state.
#   cd infrastructure/terraform/bootstrap
#   terraform init && terraform apply -var state_bucket_name=<tên-bucket-duy-nhất-toàn-cầu>
# State của chính bootstrap nằm ở local (file nhỏ, chỉ chứa bucket này).
terraform {
  required_version = ">= 1.10.0"
  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 6.0"
    }
  }
}

provider "aws" {
  region = var.aws_region
  default_tags {
    tags = { Project = "fintech-platform", ManagedBy = "Terraform", Purpose = "terraform-state" }
  }
}

variable "aws_region" {
  type    = string
  default = "us-east-1"
}
variable "state_bucket_name" {
  description = "Tên bucket phải duy nhất trên toàn AWS, ví dụ fintech-platform-tfstate-<account-id>"
  type        = string
}

resource "aws_s3_bucket" "state" {
  bucket = var.state_bucket_name
  lifecycle { prevent_destroy = true }
}

resource "aws_s3_bucket_versioning" "state" {
  bucket = aws_s3_bucket.state.id
  versioning_configuration { status = "Enabled" } # khôi phục được state cũ nếu bị hỏng
}

resource "aws_s3_bucket_server_side_encryption_configuration" "state" {
  bucket = aws_s3_bucket.state.id
  rule {
    apply_server_side_encryption_by_default { sse_algorithm = "aws:kms" }
    bucket_key_enabled = true
  }
}

resource "aws_s3_bucket_public_access_block" "state" {
  bucket                  = aws_s3_bucket.state.id
  block_public_acls       = true
  block_public_policy     = true
  ignore_public_acls      = true
  restrict_public_buckets = true
}

resource "aws_s3_bucket_policy" "state" {
  bucket = aws_s3_bucket.state.id
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Sid       = "DenyInsecureTransport"
      Effect    = "Deny"
      Principal = "*"
      Action    = "s3:*"
      Resource  = [aws_s3_bucket.state.arn, "${aws_s3_bucket.state.arn}/*"]
      Condition = { Bool = { "aws:SecureTransport" = "false" } }
    }]
  })
  depends_on = [aws_s3_bucket_public_access_block.state]
}

output "state_bucket_name" { value = aws_s3_bucket.state.bucket }
