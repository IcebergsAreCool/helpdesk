# Each module connects as its own user. It may write to its own topic and
# its dead-letter topic, read the topics it consumes, and use the consumer
# groups that start with its name. A bug that made one module publish to
# another module's topic fails with an authorization error.
locals {
  modules = {
    "tickets" = {
      reads = ["helpdesk.customers", "helpdesk.teams", "helpdesk.service-levels", "helpdesk.tickets"]
    }
    "customers" = {
      reads = []
    }
    "teams" = {
      reads = ["helpdesk.tickets", "helpdesk.service-levels"]
    }
    "service-levels" = {
      reads = ["helpdesk.tickets", "helpdesk.customers"]
    }
  }

  reads = merge([
    for module, settings in local.modules : {
      for topic in settings.reads : "${module}:${topic}" => { module = module, topic = topic }
    }
  ]...)

  consumers = { for module, settings in local.modules : module => settings if length(settings.reads) > 0 }
}

resource "kafka_acl" "write_own_topic" {
  for_each            = local.modules
  resource_name       = "helpdesk.${each.key}"
  resource_type       = "Topic"
  acl_principal       = "User:helpdesk-${each.key}"
  acl_host            = "*"
  acl_operation       = "Write"
  acl_permission_type = "Allow"
}

resource "kafka_acl" "write_dead_letters" {
  for_each            = local.consumers
  resource_name       = "helpdesk.${each.key}.dead-letters"
  resource_type       = "Topic"
  acl_principal       = "User:helpdesk-${each.key}"
  acl_host            = "*"
  acl_operation       = "Write"
  acl_permission_type = "Allow"
}

resource "kafka_acl" "read_topic" {
  for_each            = local.reads
  resource_name       = each.value.topic
  resource_type       = "Topic"
  acl_principal       = "User:helpdesk-${each.value.module}"
  acl_host            = "*"
  acl_operation       = "Read"
  acl_permission_type = "Allow"
}

resource "kafka_acl" "consumer_groups" {
  for_each                     = local.consumers
  resource_name                = "helpdesk-${each.key}-"
  resource_type                = "Group"
  resource_pattern_type_filter = "Prefixed"
  acl_principal                = "User:helpdesk-${each.key}"
  acl_host                     = "*"
  acl_operation                = "Read"
  acl_permission_type          = "Allow"
}
