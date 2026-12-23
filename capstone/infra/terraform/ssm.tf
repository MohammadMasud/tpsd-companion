# Application configuration and secrets in SSM Parameter Store (SecureString for secrets).
# The EC2 host reads /<project>/<environment>/* at container start (see user_data.sh.tftpl).

locals {
  ssm_prefix = "/${var.project}/${var.environment}"
}

resource "random_bytes" "jwt_secret" {
  length = 48 # 384 bits, comfortably above the 256-bit minimum for HS256
}

resource "aws_ssm_parameter" "db_url" {
  name  = "${local.ssm_prefix}/SPRING_DATASOURCE_URL"
  type  = "String"
  value = "jdbc:postgresql://${aws_db_instance.this.address}:${aws_db_instance.this.port}/${var.db_name}"
}

resource "aws_ssm_parameter" "db_username" {
  name  = "${local.ssm_prefix}/SPRING_DATASOURCE_USERNAME"
  type  = "String"
  value = var.db_username
}

resource "aws_ssm_parameter" "db_password" {
  name  = "${local.ssm_prefix}/SPRING_DATASOURCE_PASSWORD"
  type  = "SecureString"
  value = random_password.db.result
}

resource "aws_ssm_parameter" "jwt_secret" {
  name  = "${local.ssm_prefix}/APP_JWT_SECRET"
  type  = "SecureString"
  value = random_bytes.jwt_secret.base64
}

resource "aws_ssm_parameter" "jwt_expiration" {
  name  = "${local.ssm_prefix}/APP_JWT_EXPIRATION_MINUTES"
  type  = "String"
  value = tostring(var.jwt_expiration_minutes)
}

resource "aws_ssm_parameter" "cors_origins" {
  name  = "${local.ssm_prefix}/APP_CORS_ALLOWED_ORIGINS"
  type  = "String"
  value = "https://${aws_cloudfront_distribution.this.domain_name}"
}

# Image tag the host should run. The deploy workflow updates it, so Terraform ignores later changes.
resource "aws_ssm_parameter" "backend_image_tag" {
  name  = "/${var.project}/${var.environment}-deploy/BACKEND_IMAGE_TAG"
  type  = "String"
  value = "none"

  lifecycle {
    ignore_changes = [value]
  }
}
