# The helpdesk's topics in the central Kafka, created with the messaging
# team's module and its standard settings (Chapter 16). Each module publishes
# to exactly one topic; the dead-letter topics take what a consumer could not
# process.
module "topic_tickets" {
  source     = "git::https://git.example.com/messaging/terraform-modules.git//topic?ref=v4.2.0"
  name       = "helpdesk.tickets"
  partitions = 12
  retention  = "14d"
}

# Compacted: Kafka keeps the latest event for every key forever, so the other
# modules can rebuild their local copies of contracts from the beginning.
module "topic_customers" {
  source         = "git::https://git.example.com/messaging/terraform-modules.git//topic?ref=v4.2.0"
  name           = "helpdesk.customers"
  partitions     = 3
  cleanup_policy = "compact"
}

module "topic_teams" {
  source     = "git::https://git.example.com/messaging/terraform-modules.git//topic?ref=v4.2.0"
  name       = "helpdesk.teams"
  partitions = 3
  retention  = "14d"
}

module "topic_service_levels" {
  source     = "git::https://git.example.com/messaging/terraform-modules.git//topic?ref=v4.2.0"
  name       = "helpdesk.service-levels"
  partitions = 3
  retention  = "14d"
}

module "dead_letters" {
  for_each   = toset(["tickets", "teams", "service-levels"])
  source     = "git::https://git.example.com/messaging/terraform-modules.git//topic?ref=v4.2.0"
  name       = "helpdesk.${each.key}.dead-letters"
  partitions = 1
  retention  = "30d"
}
