package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.TicketId;
import java.time.Instant;

public record TicketClosed(TicketId ticketId, Instant closedAt) implements TicketEvent {
}
