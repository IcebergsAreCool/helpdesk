package com.example.helpdesk.servicelevels.adapters.messaging;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.platform.messaging.IncomingEvent;
import com.example.helpdesk.platform.messaging.ProcessedEvents;
import com.example.helpdesk.platform.messaging.UnreadableEvent;
import com.example.helpdesk.platform.observability.InModule;
import com.example.helpdesk.servicelevels.application.ClockChanges;
import com.example.helpdesk.servicelevels.application.StartClock;
import com.example.helpdesk.servicelevels.application.StartClockCommand;
import com.example.helpdesk.servicelevels.domain.Priority;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.smallrye.common.annotation.Identifier;
import io.smallrye.reactive.messaging.annotations.Blocking;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.eclipse.microprofile.reactive.messaging.Incoming;

/**
 * Starts, pauses, resumes, and stops each ticket's clock, from
 * {@code helpdesk.tickets}. The clock uses the times in the events, not the
 * time of processing, so a late event still gives the right deadline.
 */
@ApplicationScoped
@InModule("service-levels")
public class TicketEventsConsumer {

    private static final String CONSUMER = "service-levels-ticket-events";

    private final ObjectMapper json;
    private final ProcessedEvents processed;
    private final StartClock startClock;
    private final ClockChanges clocks;

    TicketEventsConsumer(ObjectMapper json, @Identifier("service-levels") ProcessedEvents processed,
                         StartClock startClock, ClockChanges clocks) {
        this.json = json;
        this.processed = processed;
        this.startClock = startClock;
        this.clocks = clocks;
    }

    @Incoming("service-levels-ticket-events")
    @Blocking
    @Retry(maxRetries = 3, delay = 1, delayUnit = ChronoUnit.SECONDS, abortOn = UnreadableEvent.class)
    public void on(String payload) {
        var event = read(payload);
        QuarkusTransaction.requiringNew().run(() -> {
            if (!processed.firstTime(CONSUMER, event.eventId())) {
                return;
            }
            var actor = Actor.forEvent("tickets");
            switch (event) {
                case TicketCreated e -> startClock.start(
                        new StartClockCommand(e.ticket(), e.customer(), e.priority(), e.at()), actor);
                case FirstResponseGiven e -> clocks.respond(e.ticket(), e.at(), actor);
                case TicketWaitingForCustomer e -> clocks.pause(e.ticket(), e.at(), actor);
                case CustomerReplied e -> clocks.resume(e.ticket(), e.at(), actor);
                case TicketReclassified e -> clocks.reprioritize(e.ticket(), e.priority(), actor);
                case TicketResolved e -> clocks.stop(e.ticket(), e.at(), actor);
                case TicketReopened e -> clocks.resume(e.ticket(), e.at(), actor);
                case Ignored _ -> { }
            }
        });
    }

    /** The Service levels module's own view of the ticket events: only the fields it needs. */
    sealed interface TicketMessage {
        UUID eventId();
    }

    record TicketCreated(UUID eventId, TicketId ticket, CustomerId customer, Priority priority, Instant at)
            implements TicketMessage {}

    record FirstResponseGiven(UUID eventId, TicketId ticket, Instant at) implements TicketMessage {}

    record TicketWaitingForCustomer(UUID eventId, TicketId ticket, Instant at) implements TicketMessage {}

    record CustomerReplied(UUID eventId, TicketId ticket, Instant at) implements TicketMessage {}

    record TicketReclassified(UUID eventId, TicketId ticket, Priority priority) implements TicketMessage {}

    record TicketResolved(UUID eventId, TicketId ticket, Instant at) implements TicketMessage {}

    record TicketReopened(UUID eventId, TicketId ticket, Instant at) implements TicketMessage {}

    record Ignored(UUID eventId) implements TicketMessage {}

    TicketMessage read(String payload) {
        var event = IncomingEvent.parse(json, payload);
        if (event.version() != 1) {
            return new Ignored(event.eventId());   // a version this reader does not know
        }
        try {
            var id = event.eventId();
            return switch (event.type()) {
                case "TicketCreated" -> new TicketCreated(id, ticket(event), new CustomerId(event.text("customerId")),
                        Priority.valueOf(event.text("priority")), event.occurredAt());
                case "FirstResponseGiven" -> new FirstResponseGiven(id, ticket(event), event.occurredAt());
                case "TicketWaitingForCustomer" -> new TicketWaitingForCustomer(id, ticket(event), event.occurredAt());
                case "CustomerReplied" -> new CustomerReplied(id, ticket(event), event.occurredAt());
                case "TicketReclassified" -> new TicketReclassified(id, ticket(event),
                        Priority.valueOf(event.text("priority")));
                case "TicketResolved" -> new TicketResolved(id, ticket(event), event.occurredAt());
                case "TicketReopened" -> new TicketReopened(id, ticket(event), event.occurredAt());
                default -> new Ignored(id);
            };
        } catch (IllegalArgumentException e) {
            throw new UnreadableEvent("Cannot read " + event.type() + " " + event.eventId(), e);
        }
    }

    private static TicketId ticket(IncomingEvent event) {
        return new TicketId(event.uuid("ticketId"));
    }
}
