# The alerts watch symptoms that users feel, and there are few of them
# (Chapters 09 and 21). Each has a runbook in deploy/runbooks/.
resource "grafana_rule_group" "helpdesk" {
  name             = "helpdesk"
  folder_uid       = grafana_folder.helpdesk.uid
  interval_seconds = 60

  rule {
    name      = "Ticket updates fail"
    condition = "B"
    for       = "5m"
    labels    = { severity = "page", team = "helpdesk" }
    annotations = {
      summary     = "More than 1 percent of requests to /api/tickets failed for five minutes."
      runbook_url = "${var.runbook_base_url}/ticket-updates-fail"
    }

    data {
      ref_id         = "A"
      datasource_uid = var.mimir_datasource_uid
      relative_time_range {
        from = 300
        to   = 0
      }
      model = jsonencode({ expr = "sum(rate(http_server_requests_milliseconds_count{service_name=\"helpdesk\", uri=~\"/api/tickets.*\", status=~\"5..\"}[5m])) / sum(rate(http_server_requests_milliseconds_count{service_name=\"helpdesk\", uri=~\"/api/tickets.*\"}[5m]))" })
    }

    data {
      ref_id         = "B"
      datasource_uid = "__expr__"
      relative_time_range {
        from = 0
        to   = 0
      }
      model = jsonencode({
        type       = "threshold"
        expression = "A"
        conditions = [{ evaluator = { type = "gt", params = [0.01] } }]
      })
    }
  }

  rule {
    name      = "Tickets wait for a team"
    condition = "B"
    for       = "5m"
    labels    = { severity = "page", team = "helpdesk" }
    annotations = {
      summary     = "A new ticket has waited more than 10 minutes for a team."
      runbook_url = "${var.runbook_base_url}/tickets-wait-for-team"
    }

    data {
      ref_id         = "A"
      datasource_uid = var.mimir_datasource_uid
      relative_time_range {
        from = 600
        to   = 0
      }
      model = jsonencode({ expr = "max(helpdesk_tickets_unassigned_oldest_age_seconds{service_name=\"helpdesk\"})" })
    }

    data {
      ref_id         = "B"
      datasource_uid = "__expr__"
      relative_time_range {
        from = 0
        to   = 0
      }
      model = jsonencode({
        type       = "threshold"
        expression = "A"
        conditions = [{ evaluator = { type = "gt", params = [600] } }]
      })
    }
  }

  rule {
    name      = "Outbox falls behind"
    condition = "B"
    for       = "5m"
    labels    = { severity = "page", team = "helpdesk" }
    annotations = {
      summary     = "More than 1,000 events wait in a module's outbox."
      runbook_url = "${var.runbook_base_url}/outbox-behind"
    }

    data {
      ref_id         = "A"
      datasource_uid = var.mimir_datasource_uid
      relative_time_range {
        from = 600
        to   = 0
      }
      model = jsonencode({ expr = "max by (module) (helpdesk_outbox_pending{service_name=\"helpdesk\"})" })
    }

    data {
      ref_id         = "B"
      datasource_uid = "__expr__"
      relative_time_range {
        from = 0
        to   = 0
      }
      model = jsonencode({
        type       = "threshold"
        expression = "A"
        conditions = [{ evaluator = { type = "gt", params = [1000] } }]
      })
    }
  }

  rule {
    name      = "Events fail"
    condition = "B"
    for       = "0s"
    labels    = { severity = "page", team = "helpdesk" }
    annotations = {
      summary     = "An event could not be processed and was moved to a dead-letter topic."
      runbook_url = "${var.runbook_base_url}/dead-letters"
    }

    data {
      ref_id         = "A"
      datasource_uid = var.mimir_datasource_uid
      relative_time_range {
        from = 900
        to   = 0
      }
      model = jsonencode({ expr = "sum by (module) (increase(helpdesk_events_dead_letters_total{service_name=\"helpdesk\"}[15m]))" })
    }

    data {
      ref_id         = "B"
      datasource_uid = "__expr__"
      relative_time_range {
        from = 0
        to   = 0
      }
      model = jsonencode({
        type       = "threshold"
        expression = "A"
        conditions = [{ evaluator = { type = "gt", params = [0] } }]
      })
    }
  }

  rule {
    name      = "Suggestions fail"
    condition = "B"
    for       = "10m"
    labels    = { severity = "ticket", team = "helpdesk" }
    annotations = {
      summary     = "More than half of the triage calls failed in the last hour."
      runbook_url = "${var.runbook_base_url}/suggestions-fail"
    }

    data {
      ref_id         = "A"
      datasource_uid = var.mimir_datasource_uid
      relative_time_range {
        from = 3600
        to   = 0
      }
      model = jsonencode({ expr = "sum(increase(helpdesk_ai_failures_total{service_name=\"helpdesk\", feature=\"triage\"}[1h])) / clamp_min(sum(increase(helpdesk_tickets_created_total{service_name=\"helpdesk\", outcome=\"created\"}[1h])), 1)" })
    }

    data {
      ref_id         = "B"
      datasource_uid = "__expr__"
      relative_time_range {
        from = 0
        to   = 0
      }
      model = jsonencode({
        type       = "threshold"
        expression = "A"
        conditions = [{ evaluator = { type = "gt", params = [0.5] } }]
      })
    }
  }
}
