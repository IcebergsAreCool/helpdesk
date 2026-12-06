# The backend's own client. Confidential, with the authorization code flow
# for the web app's login (Chapter 17).
resource "keycloak_openid_client" "helpdesk" {
  realm_id                        = var.realm_id
  client_id                       = "helpdesk"
  name                            = "Helpdesk"
  access_type                     = "CONFIDENTIAL"
  standard_flow_enabled           = true
  direct_access_grants_enabled    = false
  valid_redirect_uris             = ["https://${var.host}/*"]
  valid_post_logout_redirect_uris = ["https://${var.host}/"]
}

resource "keycloak_client_scope_assignments" "helpdesk" {
  realm_id  = var.realm_id
  client_id = keycloak_openid_client.helpdesk.id
  default_scopes = [
    "basic",
    "profile",
    "email",
    "roles",
    "web-origins",
    keycloak_openid_client_scope.helpdesk_api.name,
  ]
  optional_scopes = []
}
