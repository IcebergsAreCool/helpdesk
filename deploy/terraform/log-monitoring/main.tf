# The log monitoring offers no Terraform provider, only a REST API. This
# resource runs the upload script whenever the rules change; the script
# replaces all of the helpdesk's rules at once, so running it twice changes
# nothing (Chapter 09).
terraform {
  required_version = ">= 1.9"

  # The state belongs to the department that applies this configuration. Its
  # pipeline passes the address, and so does the helpdesk's pipeline, with
  # read-only access, for the plan in a pull request (Chapter 22).
  backend "http" {}
}

variable "log_monitoring_url" {
  description = "The base URL of the log monitoring's API"
  type        = string
}

resource "terraform_data" "log_rules" {
  triggers_replace = [filesha256("${path.module}/log-rules.yaml")]

  provisioner "local-exec" {
    command = "${path.module}/upload-rules.sh ${path.module}/log-rules.yaml"
    environment = {
      LOG_MONITORING_URL = var.log_monitoring_url
    }
  }
}
