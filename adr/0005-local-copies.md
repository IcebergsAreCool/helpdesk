# 5. Local copies instead of calls between modules

Status: accepted

## Context

Service levels needs a customer's contract terms to compute deadlines, and
Tickets needs to know which team a ticket is assigned to, who belongs to
that team, and whether the ticket's deadline is at risk. Calling the
other module when the data is needed couples the availability of both, and
makes every use case depend on another module's interface.

## Decision

A module keeps a local copy of the data it needs from another module,
updated by that module's events. Service levels keeps the contract terms;
Tickets keeps the teams with their members and customers, the customers'
contracts, the assignment of each ticket, and the status of its deadlines.
A copy holds only the fields its module uses.

## Consequences

Each module works on its own when another is slow or down. A copy can be a
moment behind; the events carry enough to bring it up to date, and the
copies are idempotent. The customers' topic is compacted, so a copy of the
contracts can be rebuilt from its beginning; every event on it therefore
has the key of the fact it describes, such as a contact's ID for its
erasure (Chapter 16). Some data is stored more than once, and each event
schema becomes a contract that changes only compatibly (Chapter 10).
