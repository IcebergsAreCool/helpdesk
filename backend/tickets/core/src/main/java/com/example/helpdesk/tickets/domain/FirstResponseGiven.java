package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.TicketId;
import java.time.Instant;

public record FirstResponseGiven(TicketId ticketId, AgentId by, Instant givenAt) implements TicketEvent {
}
