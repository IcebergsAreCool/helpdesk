package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import java.time.Instant;
import java.util.Optional;

/** An agent changed the category or priority, or asked for the ticket to be moved to another team. */
public record TicketReclassified(TicketId ticketId, Category category, Priority priority,
                                 Optional<TeamId> moveToTeam, Instant reclassifiedAt) implements TicketEvent {
}
