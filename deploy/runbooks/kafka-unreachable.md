# Kafka unreachable

**Rule:** `helpdesk-kafka-unreachable`, five entries with
`errorCode="HD-KAFKA-001"` within five minutes. The outbox relay cannot
publish. The application keeps working and writes its events to the outbox;
other modules see the changes late.

## Look first

The log entry names the module and contains the client's exception. Compare
the modules: if all four fail, Kafka itself or the network is the problem;
if one fails, its credentials are.

## Usual causes

| Exception | Cause | What to do |
| --- | --- | --- |
| `SaslAuthenticationException` for one module | The module's Kafka password was rotated, but the secret was not | Update the secret `helpdesk-kafka-<module>`; the pods pick it up on restart |
| `TopicAuthorizationException` | An access right is missing, often after a new topic | Check `deploy/terraform/kafka/acls.tf` against the module's channels |
| Timeouts in all modules | Kafka or the network to it is down | Check the messaging team's status page; nothing is lost while the outbox holds the events |
