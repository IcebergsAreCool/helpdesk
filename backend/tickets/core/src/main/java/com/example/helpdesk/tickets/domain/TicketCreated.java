package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TicketId;
import java.time.Instant;

public record TicketCreated(TicketId ticketId, TicketNumber number, CustomerId customerId,
                            Category category, Priority priority, Instant createdAt)
        implements TicketEvent {
}
