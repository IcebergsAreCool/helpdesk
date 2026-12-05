package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Violation;
import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketState;
import java.time.Instant;
import java.util.List;

public sealed interface ReopenTicketOutcome {
    record Done(TicketNumber number, long version) implements ReopenTicketOutcome {}
    record NotFound(TicketNumber number) implements ReopenTicketOutcome {}
    record NotAllowed(String reason) implements ReopenTicketOutcome {}
    record NotResolved(TicketNumber number, TicketState state) implements ReopenTicketOutcome {}
    record PeriodExpired(TicketNumber number, Instant deadline) implements ReopenTicketOutcome {}
    record Conflict(TicketNumber number) implements ReopenTicketOutcome {}
    record Rejected(List<Violation> violations) implements ReopenTicketOutcome {}
}
