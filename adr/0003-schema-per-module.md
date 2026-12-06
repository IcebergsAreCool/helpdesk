# 3. One schema and one database user per module

Status: accepted

## Context

The database team runs PostgreSQL for the company; the helpdesk gets one
database. If all modules share one schema, a query in one module soon
reads another module's tables, and the border of record 1 disappears where
no architecture test sees it.

## Decision

Each module has its own schema, its own database user that may use only
that schema, its own Hibernate persistence unit and datasource, and its own
Flyway migrations. The user's search path selects the schema, so the
mappings name no schema.

## Consequences

The database enforces the borders. A transaction never spans two modules,
which record 4 requires anyway. Four datasources mean four connection pools
and four sets of credentials in each environment. Moving a module into its
own service moves no data.
