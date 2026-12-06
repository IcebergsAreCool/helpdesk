# Ticket updates fail

**Alert:** more than 1 percent of requests to `/api/tickets` answered with a
5xx status for five minutes. Users see errors when they open, comment on, or
resolve tickets.

## Look first

Open the dashboard *Helpdesk overview*, row *Is the application healthy?*.
The panel *Requests per second, by status* shows when the errors began, and
*95th percentile of request duration* shows whether requests also became
slow. Then search the logs for errors of the Tickets module:
`{service_name="helpdesk"} | json | module="tickets" | level="ERROR"`.
Each entry links to its trace, which shows the failing step.

## Usual causes

| What the logs show | Cause | What to do |
| --- | --- | --- |
| `HD-DB-001` | The Tickets database is unreachable or out of connections | Follow [database-unreachable](database-unreachable.md) |
| `HD-STORE-001` on uploads only | The object storage is unreachable | Follow [storage-unreachable](storage-unreachable.md) |
| Errors began with a deployment | A bug in the new version | Roll back in Argo CD to the previous version of `values-prod.yaml`, then investigate |
| Timeouts, connection pool exhausted | A slow query, often after a data change | Find the slow statement in the trace, and check `pg_stat_activity` with the database team |

A rollback is always safe for the application itself: migrations are only
ever additive within a release (Chapter 24).
