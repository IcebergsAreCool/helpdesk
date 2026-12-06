# Runbooks of the helpdesk

One page for each Grafana alert and each log-monitoring rule. Each page says
what the alert means, where to look first, and what to do about the usual
causes. The pipeline publishes this folder to
`https://runbooks.example.com/helpdesk/` with every release.

| Page | Raised by | Calls |
| --- | --- | --- |
| [ticket-updates-fail](ticket-updates-fail.md) | Grafana alert | On-call developer |
| [tickets-wait-for-team](tickets-wait-for-team.md) | Grafana alert | On-call developer |
| [outbox-behind](outbox-behind.md) | Grafana alert | On-call developer |
| [dead-letters](dead-letters.md) | Grafana alert | On-call developer |
| [suggestions-fail](suggestions-fail.md) | Grafana alert | Ticket for the team, no call |
| [kafka-unreachable](kafka-unreachable.md) | Log rule `HD-KAFKA-001` | Incident, severity 2 |
| [database-unreachable](database-unreachable.md) | Log rule `HD-DB-001` | Incident, severity 1 |
| [storage-unreachable](storage-unreachable.md) | Log rule `HD-STORE-001` | Incident, severity 3 |

Every log entry of the helpdesk carries `service.name`, `module`, and, for
known problems, `errorCode`. In Grafana, the query
`{service_name="helpdesk"} | json | errorCode != ""` shows all known
problems of the last hour, and each entry links to its trace.
