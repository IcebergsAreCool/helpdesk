# Each permission is a small client role; each job role is a composite role
# that contains its permissions. The application checks only permissions.
# RealmRolesTest in backend/app compares these roles with the development realm.
locals {
  permissions = {
    "ticket:create"     = "Open tickets"
    "ticket:read"       = "Read tickets"
    "ticket:comment"    = "Comment on tickets"
    "ticket:resolve"    = "Resolve tickets"
    "ticket:reopen"     = "Reopen resolved tickets"
    "ticket:reassign"   = "Move tickets to another team or agent"
    "ticket:prioritize" = "Change the priority of tickets"
    "suggestion:review" = "Accept or change AI suggestions"
    "contract:maintain" = "Maintain customers, contacts, and contracts"
    "team:maintain"     = "Maintain teams and skills"
    "audit:read"        = "Read audit trails"
  }

  job_roles = {
    "customer-contact"       = ["ticket:create", "ticket:read", "ticket:comment", "ticket:reopen"]
    "support-agent"          = ["ticket:read", "ticket:comment", "ticket:resolve", "suggestion:review"]
    "contract-administrator" = ["contract:maintain"]
    "team-administrator"     = ["team:maintain"]
    "auditor"                = ["ticket:read", "audit:read"]
    "partner-system"         = ["ticket:create", "ticket:read"]
  }
}

resource "keycloak_role" "permission" {
  for_each    = local.permissions
  realm_id    = var.realm_id
  client_id   = keycloak_openid_client.helpdesk.id
  name        = each.key
  description = each.value
}

resource "keycloak_role" "job" {
  for_each        = local.job_roles
  realm_id        = var.realm_id
  client_id       = keycloak_openid_client.helpdesk.id
  name            = each.key
  composite_roles = [for permission in each.value : keycloak_role.permission[permission].id]
}

# A team lead is a support agent who may also move and prioritize tickets.
resource "keycloak_role" "team_lead" {
  realm_id  = var.realm_id
  client_id = keycloak_openid_client.helpdesk.id
  name      = "team-lead"
  composite_roles = [
    keycloak_role.job["support-agent"].id,
    keycloak_role.permission["ticket:reassign"].id,
    keycloak_role.permission["ticket:prioritize"].id,
  ]
}
