# What differs in production. Each department's pipeline passes the
# variables its configuration declares and ignores the rest.
environment  = "prod"
host         = "helpdesk.example.com"
s3_host      = "s3.storage.example.com"
keycloak_url = "https://login.example.com"
realm_id     = "company"

log_monitoring_url   = "https://log-monitoring.example.com"
mimir_datasource_uid = "mimir-prod"

# The smoke test logs in as a partner of the test organization (Chapter 23).
partners = {
  "acme-monitoring" = "acme"
  "globex-erp"      = "globex"
  "smoke-test"      = "smoke-test"
}

rate_limits = {
  partners = {
    "acme-monitoring" = 600
    "globex-erp"      = 300
  }
  assistants = 60
  people     = 1200
}
