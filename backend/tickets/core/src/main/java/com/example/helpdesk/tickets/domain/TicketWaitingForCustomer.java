package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.TicketId;
import java.time.Instant;

public record TicketWaitingForCustomer(TicketId ticketId, Instant since) implements TicketEvent {
}
