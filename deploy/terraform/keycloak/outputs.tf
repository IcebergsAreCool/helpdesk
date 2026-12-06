output "helpdesk_client_id" {
  description = "The ID of the helpdesk client, for the application's OIDC configuration"
  value       = keycloak_openid_client.helpdesk.client_id
}

output "partner_client_ids" {
  description = "The client IDs of the partner systems; their secrets go through the company's process for secrets"
  value       = { for partner, client in keycloak_openid_client.partner : partner => client.client_id }
}
