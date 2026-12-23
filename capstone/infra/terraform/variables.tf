variable "aws_region" {
  description = "AWS region to deploy into."
  type        = string
  default     = "us-east-1"
}

variable "project" {
  description = "Project name, used as a prefix for resource names."
  type        = string
  default     = "taskmanager"
}

variable "environment" {
  description = "Environment name (e.g. dev, prod). Used in names and the SSM parameter path /<project>/<environment>/."
  type        = string
  default     = "dev"
}

variable "vpc_cidr" {
  description = "CIDR block for the VPC."
  type        = string
  default     = "10.0.0.0/16"
}

variable "instance_type" {
  description = "EC2 instance type for the backend container host."
  type        = string
  default     = "t3.small"
}

variable "db_instance_class" {
  description = "RDS instance class."
  type        = string
  default     = "db.t4g.micro"
}

variable "db_allocated_storage" {
  description = "RDS storage in GiB."
  type        = number
  default     = 20
}

variable "db_engine_version" {
  description = "PostgreSQL major version for RDS."
  type        = string
  default     = "16"
}

variable "db_name" {
  description = "Database name."
  type        = string
  default     = "taskmanager"
}

variable "db_username" {
  description = "Master username for RDS."
  type        = string
  default     = "taskmanager"
}

variable "db_deletion_protection" {
  description = "Protect the RDS instance from deletion. Set true for anything you care about."
  type        = bool
  default     = false
}

variable "db_skip_final_snapshot" {
  description = "Skip the final snapshot on destroy (true is convenient for a learning sandbox)."
  type        = bool
  default     = true
}

variable "jwt_expiration_minutes" {
  description = "JWT lifetime in minutes (APP_JWT_EXPIRATION_MINUTES)."
  type        = number
  default     = 60
}

variable "cloudfront_price_class" {
  description = "CloudFront price class. PriceClass_100 is the cheapest (NA + EU edges)."
  type        = string
  default     = "PriceClass_100"
}

variable "github_repository" {
  description = "GitHub repository allowed to assume the deploy role via OIDC, as 'owner/repo'. Leave empty to skip creating the deploy role."
  type        = string
  default     = ""
}

variable "create_github_oidc_provider" {
  description = "Create the GitHub Actions OIDC identity provider. Only one can exist per AWS account; set false if it already exists."
  type        = bool
  default     = true
}
