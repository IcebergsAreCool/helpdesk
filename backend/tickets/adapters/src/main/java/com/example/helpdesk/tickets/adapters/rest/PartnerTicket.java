package com.example.helpdesk.tickets.adapters.rest;

import com.example.helpdesk.tickets.application.TicketView;
import java.time.Instant;
import java.util.Optional;

/** What a partner's system needs to follow a ticket: its state, and the solution once there is one. */
public record PartnerTicket(String number, String title, String status, String priority, Instant createdAt,
                            Optional<String> solution) {

    static PartnerTicket from(TicketView view) {
        return new PartnerTicket(view.number().value(), view.title(), view.status().name(), view.priority().name(),
                view.createdAt(), view.solution());
    }
}
