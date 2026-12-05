package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.TicketId;
import java.time.Instant;

public record TicketReopened(TicketId ticketId, String reason, Instant reopenedAt) implements TicketEvent {
}
