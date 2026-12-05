package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.tickets.domain.Category;
import com.example.helpdesk.tickets.domain.Priority;
import com.example.helpdesk.tickets.domain.ServiceLevelStatus;
import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketStatus;
import java.time.Instant;
import java.util.Optional;

/** What a list shows of a ticket: no description, no comments. */
public record TicketSummary(TicketNumber number, String title, Category category, Priority priority,
                            TicketStatus status, CustomerId customer, Optional<TeamId> team,
                            Optional<AgentId> agent, Instant createdAt, ServiceLevelStatus serviceLevel) {
}
