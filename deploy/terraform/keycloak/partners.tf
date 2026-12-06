# Each partner system gets its own client, which logs in without a user. A
# fixed claim names the one customer organization it works for, so that a
# partner can never open a ticket for another organization.
resource "keycloak_openid_client" "partner" {
  for_each                 = var.partners
  realm_id                 = var.realm_id
  client_id                = "partner-${each.key}"
  access_type              = "CONFIDENTIAL"
  service_accounts_enabled = true
  standard_flow_enabled    = false
}

resource "keycloak_client_scope_assignments" "partner" {
  for_each        = var.partners
  realm_id        = var.realm_id
  client_id       = keycloak_openid_client.partner[each.key].id
  default_scopes  = ["basic", "roles", keycloak_openid_client_scope.helpdesk_api.name]
  optional_scopes = []
}

resource "keycloak_openid_client_service_account_role" "partner" {
  for_each                = var.partners
  realm_id                = var.realm_id
  service_account_user_id = keycloak_openid_client.partner[each.key].service_account_user_id
  client_id               = keycloak_openid_client.helpdesk.id
  role                    = keycloak_role.job["partner-system"].name
}

resource "keycloak_openid_hardcoded_claim_protocol_mapper" "partner_organization" {
  for_each    = var.partners
  realm_id    = var.realm_id
  client_id   = keycloak_openid_client.partner[each.key].id
  name        = "organization"
  claim_name  = "organization"
  claim_value = each.value
}
