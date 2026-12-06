# The helpdesk's dashboards in the central Grafana. A dashboard is designed in
# Grafana, locally or in the test environment, and exported into this folder.
resource "grafana_folder" "helpdesk" {
  title = "Helpdesk"
}

resource "grafana_dashboard" "overview" {
  folder      = grafana_folder.helpdesk.uid
  config_json = file("${path.module}/dashboards/helpdesk-overview.json")
}
