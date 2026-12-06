# Database unreachable

**Rule:** `helpdesk-database-unreachable`, three entries with
`errorCode="HD-DB-001"` within two minutes. A module cannot reach its
database, so its requests fail. This is severity 1, because users cannot
work with the module's data.

## Look first

The `module` field names the module. Each module has its own user and
schema in the shared PostgreSQL, so compare: if all modules fail, the
database is down; if one fails, its user or its connection pool is the
problem.

## Usual causes

| What the logs show | Cause | What to do |
| --- | --- | --- |
| `password authentication failed` | The module's database password was rotated, but the secret was not | Update the secret `helpdesk-db-<module>` and restart the pods |
| `too many connections` | The pool size times the number of pods exceeds the database's limit | Lower `quarkus.datasource."<module>".jdbc.max-size` or ask the database team for a higher limit |
| Connection refused or timeouts for all modules | The database or the network is down | Call the database team; the readiness probe takes the pods out of the load balancer meanwhile |
