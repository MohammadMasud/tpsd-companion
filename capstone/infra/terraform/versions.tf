terraform {
  required_version = ">= 1.6.0"

  required_providers {
    aws = {
      source  = "hashicorp/aws"
      version = "~> 5.0"
    }
    random = {
      source  = "hashicorp/random"
      version = "~> 3.6"
    }
  }

  # Local state by default. For team use, configure a remote backend (S3 + DynamoDB lock), e.g.:
  # backend "s3" {
  #   bucket         = "my-tf-state-bucket"
  #   key            = "taskmanager/terraform.tfstate"
  #   region         = "us-east-1"
  #   dynamodb_table = "terraform-locks"
  #   encrypt        = true
  # }
  # WARNING: state contains the generated DB password and JWT secret. Keep it private and never commit it.
}

provider "aws" {
  region = var.aws_region

  default_tags {
    tags = {
      Project     = var.project
      Environment = var.environment
      ManagedBy   = "terraform"
      Source      = "tpsd-companion/capstone"
    }
  }
}
