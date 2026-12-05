package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Violation;
import com.example.helpdesk.tickets.domain.TicketNumber;
import java.util.List;

public sealed interface CreateTicketOutcome {
    record Created(TicketNumber number) implements CreateTicketOutcome {}
    record Rejected(List<Violation> violations) implements CreateTicketOutcome {}
}
