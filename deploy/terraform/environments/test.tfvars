# What differs in the test environment. Each department's pipeline passes the
# variables its configuration declares and ignores the rest.
environment  = "test"
host         = "helpdesk-test.example.com"
s3_host      = "s3-test.storage.example.com"
keycloak_url = "https://login-test.example.com"
realm_id     = "company"

log_monitoring_url   = "https://log-monitoring-test.example.com"
mimir_datasource_uid = "mimir-test"

# The smoke test logs in as a partner of the test organization (Chapter 23).
partners = {
  "acme-monitoring" = "acme"
  "smoke-test"      = "smoke-test"
}

rate_limits = {
  partners   = { "acme-monitoring" = 600 }
  assistants = 60
  people     = 1200
}
