# The helpdesk's routes in the company's API gateway. The edge team runs
# Envoy Gateway; its Terraform module applies the helpdesk's Gateway API
# resources to the shared gateway (Chapter 23).
terraform {
  required_version = ">= 1.9"

  # The state belongs to the department that applies this configuration. Its
  # pipeline passes the address, and so does the helpdesk's pipeline, with
  # read-only access, for the plan in a pull request (Chapter 22).
  backend "http" {}
}

variable "environment" {
  description = "test or prod"
  type        = string
}

variable "host" {
  description = "The host name of the helpdesk, such as helpdesk.example.com"
  type        = string
}

variable "s3_host" {
  description = "The host of this environment's object storage, such as s3.storage.example.com"
  type        = string
}

variable "keycloak_url" {
  description = "The base URL of Keycloak, such as https://login.example.com"
  type        = string
}

variable "rate_limits" {
  description = "Requests per minute: for each partner client, for AI assistants, and for everyone else"
  type = object({
    partners   = map(number)
    assistants = number
    people     = number
  })
}

module "routes" {
  source = "git::https://git.example.com/edge/terraform-modules.git//tenant-routes?ref=v2.3.0"
  tenant = "helpdesk-${var.environment}"
  manifests = [
    for file in sort(fileset("${path.module}/manifests", "*.yaml")) :
    templatefile("${path.module}/manifests/${file}", {
      environment  = var.environment
      host         = var.host
      keycloak_url = var.keycloak_url
      s3_host      = var.s3_host
      rate_limits  = var.rate_limits
    })
  ]
}
