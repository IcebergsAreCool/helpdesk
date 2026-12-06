variable "mimir_datasource_uid" {
  description = "The UID of the central Mimir data source in Grafana"
  type        = string
}

variable "runbook_base_url" {
  description = "Where the runbooks from deploy/runbooks/ are published"
  type        = string
  default     = "https://runbooks.example.com/helpdesk"
}
