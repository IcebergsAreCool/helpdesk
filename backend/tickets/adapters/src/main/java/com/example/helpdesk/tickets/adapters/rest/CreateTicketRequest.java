package com.example.helpdesk.tickets.adapters.rest;

import com.example.helpdesk.tickets.application.CreateTicketCommand;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * The limits are far above the business limits on purpose: the adapter only
 * rejects what cannot possibly be a valid request. The core checks the rules.
 */
public record CreateTicketRequest(
        @NotNull @Size(max = 1_000) String title,
        @NotNull @Size(max = 50_000) String description,
        @NotNull String category,
        @NotNull String priority) {

    CreateTicketCommand toCommand() {
        return new CreateTicketCommand(title, description, category, priority);
    }
}
