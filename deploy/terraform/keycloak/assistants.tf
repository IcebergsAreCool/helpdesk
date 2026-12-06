# AI assistants that act for a user. Public clients with PKCE, which need the
# user's consent, and whose tokens carry only the roles listed here, even if
# the user has more (Chapter 07: an agent never has more rights than its user).
resource "keycloak_openid_client" "assistant" {
  realm_id                   = var.realm_id
  client_id                  = "assistant-desktop"
  access_type                = "PUBLIC"
  standard_flow_enabled      = true
  pkce_code_challenge_method = "S256"
  consent_required           = true
  full_scope_allowed         = false
  valid_redirect_uris        = ["http://127.0.0.1/*"]
}

resource "keycloak_client_scope_assignments" "assistant" {
  realm_id        = var.realm_id
  client_id       = keycloak_openid_client.assistant.id
  default_scopes  = ["basic", "roles", keycloak_openid_client_scope.helpdesk_api.name]
  optional_scopes = []
}

resource "keycloak_generic_role_mapper" "assistant" {
  for_each  = toset(["ticket:read", "ticket:create", "ticket:comment"])
  realm_id  = var.realm_id
  client_id = keycloak_openid_client.assistant.id
  role_id   = keycloak_role.permission[each.key].id
}
