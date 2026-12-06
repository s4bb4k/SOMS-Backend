variable "aws_region" {
  description = "AWS deployment region"
  type        = string
  default     = "us-east-2"
}

variable "aws_profile" {
  description = "AWS CLI authentication profile"
  type        = string
  default     = "soms-dev"
}

variable "project_name" {
  description = "Project name"
  type        = string
  default     = "soms"
}

variable "environment" {
  description = "Deployment environment"
  type        = string
  default     = "dev"
}

variable "alert_email" {
  description = "Email for SOMS monitoring alerts"
  type        = string
}