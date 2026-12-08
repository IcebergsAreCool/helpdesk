package com.example.helpdesk.tickets.adapters.messaging;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.platform.messaging.IncomingEvent;
import com.example.helpdesk.platform.messaging.UnreadableEvent;
import com.example.helpdesk.platform.observability.InModule;
import com.example.helpdesk.tickets.application.RememberSolvedTicket;
import com.example.helpdesk.tickets.application.SuggestTriage;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.smallrye.reactive.messaging.annotations.Blocking;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.temporal.ChronoUnit;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.eclipse.microprofile.reactive.messaging.Incoming;

/**
 * Works that follow a ticket's creation or resolution, outside the request:
 * suggesting a triage, and storing the embedding of a solved ticket. Both
 * call a model, and neither holds a transaction open while it waits. Both
 * are idempotent by nature, so this consumer needs no table of processed
 * events.
 */
@ApplicationScoped
@InModule("tickets")
public class OwnEventsConsumer {

    private final ObjectMapper json;
    private final SuggestTriage suggestTriage;
    private final RememberSolvedTicket rememberSolvedTicket;

    OwnEventsConsumer(ObjectMapper json, SuggestTriage suggestTriage, RememberSolvedTicket rememberSolvedTicket) {
        this.json = json;
        this.suggestTriage = suggestTriage;
        this.rememberSolvedTicket = rememberSolvedTicket;
    }

    @Incoming("tickets-ticket-events")
    @Blocking
    @Retry(maxRetries = 3, delay = 1, delayUnit = ChronoUnit.SECONDS, abortOn = UnreadableEvent.class)
    public void on(String payload) {
        var event = IncomingEvent.parse(json, payload);
        if (event.is("TicketCreated", 1)) {
            suggestTriage.suggest(new TicketId(event.uuid("ticketId")), Actor.forEvent("tickets"));
        } else if (event.is("TicketResolved", 1)) {
            // without an answer from the model, MissingEmbeddings calculates the embedding later
            rememberSolvedTicket.remember(new TicketId(event.uuid("ticketId")));
        }
    }
}
