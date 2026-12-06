# Events fail

**Alert:** an event could not be processed after three retries and was
moved to a dead-letter topic: `helpdesk.tickets.dead-letters`,
`helpdesk.teams.dead-letters`, or `helpdesk.service-levels.dead-letters`.
The consumer continued with the next event, so one ticket, team, or clock is
now out of step.

## Look first

The alert names the module. Its logs contain an entry with
`errorCode="HD-KAFKA-002"` and the message "An event of channel ... goes to
the dead-letter topic", with the channel and the exception. The dead-letter record carries the original payload and
the error in its headers (`dead-letter-reason`, `dead-letter-cause`).

## Usual causes

| Cause | What to do |
| --- | --- |
| The payload cannot be read: a bug in the publisher, or a new version the reader does not know | Fix the reader or the publisher. Readers ignore unknown versions, so this is a bug |
| A business rule refused the change, such as a contract for an unknown customer | Check the data in the publishing module; correct it there, which publishes a new event |
| A temporary failure that outlasted the retries, such as a database restart | Replay the event once the cause is gone |

## Replaying

Consumers are idempotent, so an event can be sent again safely. Copy the
record from the dead-letter topic back to its original topic with the
messaging team's replay tool, keeping key and payload. Never edit the
payload by hand.
