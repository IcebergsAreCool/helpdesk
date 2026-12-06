terraform {
  required_version = ">= 1.9"

  # The state belongs to the department that applies this configuration. Its
  # pipeline passes the address, and so does the helpdesk's pipeline, with
  # read-only access, for the plan in a pull request (Chapter 22).
  backend "http" {}

  required_providers {
    keycloak = {
      source  = "keycloak/keycloak"
      version = "~> 5.4"
    }
  }
}
