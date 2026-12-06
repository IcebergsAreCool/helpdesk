# The client scope that every client calling the helpdesk uses. It adds the
# customer organization of a contact and the helpdesk as the audience.
resource "keycloak_openid_client_scope" "helpdesk_api" {
  realm_id               = var.realm_id
  name                   = "helpdesk-api"
  include_in_token_scope = true
}

resource "keycloak_openid_user_attribute_protocol_mapper" "organization" {
  realm_id        = var.realm_id
  client_scope_id = keycloak_openid_client_scope.helpdesk_api.id
  name            = "organization"
  user_attribute  = "organization"
  claim_name      = "organization"
}

resource "keycloak_openid_audience_protocol_mapper" "audience" {
  realm_id                 = var.realm_id
  client_scope_id          = keycloak_openid_client_scope.helpdesk_api.id
  name                     = "helpdesk-audience"
  included_client_audience = keycloak_openid_client.helpdesk.client_id
}
