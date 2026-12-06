# Outbox falls behind

**Alert:** more than 1,000 events wait in one module's outbox. The module
works, but other modules learn about its changes late: tickets wait for a
team, and service-level clocks start late.

## Look first

The panel *Events waiting in the outbox, by module* names the module. Search
its logs for `errorCode="HD-KAFKA-001"`: the relay logs it for every batch it
cannot publish.

## Usual causes

| Cause | What to do |
| --- | --- |
| Kafka is unreachable or refuses the module's user | Follow [kafka-unreachable](kafka-unreachable.md) |
| A burst of events, such as a partner importing many tickets | Nothing; the relay publishes 100 events per second and module, and the gauge falls again |
| No instance runs the relay | The relay runs on one instance at a time, chosen by a database lock. Check that the pods are ready with `kubectl get pods -n helpdesk` |

The outbox keeps every event until it is published, so nothing is lost
while it falls behind.
