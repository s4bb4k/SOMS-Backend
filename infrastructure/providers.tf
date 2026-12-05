provider "aws" {
  region  = var.aws_region
  profile = var.aws_profile

  default_tags {
    tags = {
      Project     = upper(var.project_name)
      Environment = var.environment
      Purpose     = "Academic"
      ManagedBy   = "Terraform"
    }
  }
}
