# The groups that receive the job roles. Who belongs to which group is not
# code: it comes from the company's directory.
locals {
  groups = {
    "helpdesk-customer-contacts" = [keycloak_role.job["customer-contact"].id]
    "helpdesk-first-level"       = [keycloak_role.job["support-agent"].id]
    "helpdesk-second-level"      = [keycloak_role.job["support-agent"].id]
    "helpdesk-team-leads"        = [keycloak_role.team_lead.id]
    "helpdesk-contract-admins"   = [keycloak_role.job["contract-administrator"].id]
    "helpdesk-team-admins"       = [keycloak_role.job["team-administrator"].id]
    "helpdesk-auditors"          = [keycloak_role.job["auditor"].id]
  }
}

resource "keycloak_group" "helpdesk" {
  for_each = local.groups
  realm_id = var.realm_id
  name     = each.key
}

resource "keycloak_group_roles" "helpdesk" {
  for_each   = local.groups
  realm_id   = var.realm_id
  group_id   = keycloak_group.helpdesk[each.key].id
  role_ids   = each.value
  exhaustive = true
}
