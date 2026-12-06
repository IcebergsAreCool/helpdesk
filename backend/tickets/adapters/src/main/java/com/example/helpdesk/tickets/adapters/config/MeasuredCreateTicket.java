package com.example.helpdesk.tickets.adapters.config;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.tickets.application.CreateTicket;
import com.example.helpdesk.tickets.application.CreateTicketCommand;
import com.example.helpdesk.tickets.application.CreateTicketOutcome;
import com.example.helpdesk.tickets.application.CreateTicketOutcome.Created;
import com.example.helpdesk.tickets.application.CreateTicketOutcome.Rejected;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Locale;

/**
 * Counts created and rejected tickets per way in. A decorator in the
 * composition root, so every caller is measured, and the use case stays untouched.
 */
final class MeasuredCreateTicket implements CreateTicket {

    private final CreateTicket next;
    private final MeterRegistry registry;

    MeasuredCreateTicket(CreateTicket next, MeterRegistry registry) {
        this.next = next;
        this.registry = registry;
    }

    @Override
    public CreateTicketOutcome create(CreateTicketCommand command, Actor actor) {
        var outcome = next.create(command, actor);
        var result = switch (outcome) {
            case Created _ -> "created";
            case Rejected _ -> "rejected";
        };
        registry.counter("helpdesk.tickets.created",
                "channel", actor.channel().name().toLowerCase(Locale.ROOT), "outcome", result).increment();
        return outcome;
    }
}
