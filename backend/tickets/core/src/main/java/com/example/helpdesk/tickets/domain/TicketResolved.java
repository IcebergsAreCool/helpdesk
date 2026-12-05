package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import java.time.Instant;

public record TicketResolved(TicketId ticketId, CustomerId customerId, TeamId teamId,
                             AgentId resolvedBy, Instant resolvedAt) implements TicketEvent {
}
