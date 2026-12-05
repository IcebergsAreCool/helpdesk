package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UserId;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** All data of a ticket, for storing and loading it. Only the persistence adapter uses it. */
public record TicketSnapshot(TicketId id, TicketNumber number, CustomerId customer, UserId reporter,
                             Instant createdAt, TicketTitle title, Description description,
                             Category category, Priority priority, TicketState state,
                             Optional<Assigned> responsible, List<Comment> comments,
                             List<Attachment> attachments, long version) {

    public TicketSnapshot {
        comments = List.copyOf(comments);
        attachments = List.copyOf(attachments);
    }
}
