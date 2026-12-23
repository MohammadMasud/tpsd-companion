output "app_url" {
  description = "Public URL of the app (SPA + /api via CloudFront)."
  value       = "https://${aws_cloudfront_distribution.this.domain_name}"
}

output "cloudfront_distribution_id" {
  description = "Set as GitHub variable CLOUDFRONT_DISTRIBUTION_ID."
  value       = aws_cloudfront_distribution.this.id
}

output "spa_bucket" {
  description = "Set as GitHub variable SPA_BUCKET."
  value       = aws_s3_bucket.spa.bucket
}

output "ecr_repository_url" {
  description = "Backend image repository. Set the repository name as GitHub variable ECR_REPOSITORY."
  value       = aws_ecr_repository.backend.repository_url
}

output "ecr_repository_name" {
  description = "Set as GitHub variable ECR_REPOSITORY."
  value       = aws_ecr_repository.backend.name
}

output "backend_instance_id" {
  description = "Set as GitHub variable EC2_INSTANCE_ID. Connect with: aws ssm start-session --target <id>"
  value       = aws_instance.backend.id
}

output "backend_image_tag_parameter" {
  description = "Set as GitHub variable IMAGE_TAG_PARAMETER."
  value       = aws_ssm_parameter.backend_image_tag.name
}

output "rds_endpoint" {
  description = "Private RDS endpoint (reachable only from the backend host)."
  value       = aws_db_instance.this.address
}

output "ssm_parameter_prefix" {
  description = "Where the backend's configuration lives in SSM Parameter Store."
  value       = local.ssm_prefix
}

output "github_deploy_role_arn" {
  description = "Set as GitHub variable AWS_DEPLOY_ROLE_ARN (empty if github_repository was not set)."
  value       = one(aws_iam_role.github_deploy[*].arn)
}
