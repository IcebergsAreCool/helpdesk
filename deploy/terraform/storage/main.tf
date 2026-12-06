# The helpdesk's buckets, created with the storage team's module: one for the
# attachments of the Tickets module, and one for the frontend's files, which
# the API gateway serves (Chapters 14, 22, and 23). Each environment has its
# own storage endpoint, so the bucket names are the same everywhere.
terraform {
  required_version = ">= 1.9"

  # The state belongs to the department that applies this configuration. Its
  # pipeline passes the address, and so does the helpdesk's pipeline, with
  # read-only access, for the plan in a pull request (Chapter 22).
  backend "http" {}
}

module "attachments" {
  source = "git::https://git.example.com/storage/terraform-modules.git//bucket?ref=v3.1.0"
  name   = "helpdesk-tickets-attachments"
  owner  = "helpdesk-tickets"
  # Attachments contain personal data: encrypted, never public, and kept as
  # long as the ticket's records are kept (Chapter 05).
  encryption = "managed"
  public     = false
  versioning = false
}

module "static" {
  source = "git::https://git.example.com/storage/terraform-modules.git//bucket?ref=v3.1.0"
  name   = "helpdesk-static"
  owner  = "helpdesk-pipeline"
  # Read by the API gateway only. Old files stay for 30 days, for browsers
  # that still have an older index.html (Chapter 22).
  public  = false
  readers = ["edge-gateway"]
  lifecycle_rules = [
    { prefix = "assets/", expire_after_days = 30 },
  ]
}

output "attachments_bucket" {
  value = module.attachments.name
}

output "static_bucket" {
  value = module.static.name
}
