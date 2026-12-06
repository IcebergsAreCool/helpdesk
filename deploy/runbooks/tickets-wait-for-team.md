# Tickets wait for a team

**Alert:** the oldest ticket without a team is older than ten minutes. New
tickets are not being assigned, so nobody works on them and their deadlines
run.

## Look first

The Tickets module records a ticket's team when it receives `TicketAssigned`
from the Teams module. A ticket waits when either side of that exchange is
stuck. Check, in this order:

1. The panel *Events waiting in the outbox, by module*: if the Tickets
   outbox grows, `TicketCreated` does not reach Kafka. Follow
   [outbox-behind](outbox-behind.md).
2. The panel *Kafka consumer lag, by group*: if the group
   `helpdesk-teams-ticket-events` lags, the Teams module does not keep up or
   is stuck on one event. Look for errors with `module="teams"`.
3. The Teams module's decision: `GET /api/teams` shows the teams and their
   members. If no member of the first-level team is available, tickets are
   routed to the team but no agent is found.

## Usual causes

| Cause | What to do |
| --- | --- |
| Nobody is on the first-level team, after a reorganization | Ask a team administrator to add members in the admin screen |
| An event in the Teams consumer fails again and again | It moves to the dead-letter topic after three retries; follow [dead-letters](dead-letters.md) |
| Kafka is unreachable | Follow [kafka-unreachable](kafka-unreachable.md) |

Waiting tickets are assigned automatically as soon as the cause is fixed;
nothing needs to be replayed.
