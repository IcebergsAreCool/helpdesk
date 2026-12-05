package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Violation;
import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketState;
import java.util.List;

public sealed interface ResolveTicketOutcome {
    record Done(TicketNumber number, long version) implements ResolveTicketOutcome {}
    record NotFound(TicketNumber number) implements ResolveTicketOutcome {}
    record NotAllowed(String reason) implements ResolveTicketOutcome {}
    record NotOpen(TicketNumber number, TicketState state) implements ResolveTicketOutcome {}
    record Conflict(TicketNumber number) implements ResolveTicketOutcome {}
    record Rejected(List<Violation> violations) implements ResolveTicketOutcome {}
}
