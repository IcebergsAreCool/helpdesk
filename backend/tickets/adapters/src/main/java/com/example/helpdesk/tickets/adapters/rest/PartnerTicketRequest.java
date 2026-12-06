package com.example.helpdesk.tickets.adapters.rest;

import com.example.helpdesk.tickets.application.CreateTicketCommand;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * A ticket from a partner's system. Kept apart from the frontend's request on
 * purpose: the two APIs change for different reasons and at different times.
 */
public record PartnerTicketRequest(
        @NotNull @Size(max = 1_000) String title,
        @NotNull @Size(max = 50_000) String description,
        @NotNull String category,
        @NotNull String priority) {

    CreateTicketCommand toCommand() {
        return new CreateTicketCommand(title, description, category, priority);
    }
}
