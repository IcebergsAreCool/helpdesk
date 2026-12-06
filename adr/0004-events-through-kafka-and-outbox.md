# 4. Events between modules through Kafka and an outbox

Status: accepted

## Context

When a ticket is created, the Teams module routes it, and Service levels
starts its deadlines. CDI events inside the process would be simpler, but
they are lost when the application stops between the commit and the
handling, and they would not reach other systems or a module that becomes
its own service. Writing to the database and to Kafka in one step is not
possible without distributed transactions.

## Decision

Every event between modules, and to other systems, goes through Kafka. A
module writes its events into an outbox table in the same transaction as
its changes; a relay sends them to the module's topic, in order per
aggregate. Consumers are idempotent: they remember the events they have
processed. Each event has a versioned JSON schema, which is registered in
the company's schema registry on every release. Debezium was the
alternative for reading the outbox, at the price of another service to run.

## Consequences

No event is lost, and none is processed twice. Modules see each other's
changes a moment later, not at once; the user interface shows this where it
matters. A local Kafka is part of every test and of Docker Compose. Events
that cannot be processed go to a dead letter topic, which an alert watches.
