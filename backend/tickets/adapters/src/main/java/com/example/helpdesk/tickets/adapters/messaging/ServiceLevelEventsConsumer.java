package com.example.helpdesk.tickets.adapters.messaging;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.platform.messaging.IncomingEvent;
import com.example.helpdesk.platform.messaging.ProcessedEvents;
import com.example.helpdesk.platform.messaging.UnreadableEvent;
import com.example.helpdesk.platform.observability.InModule;
import com.example.helpdesk.tickets.application.RecordServiceLevelWarning;
import com.example.helpdesk.tickets.domain.ServiceLevelStatus;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.smallrye.reactive.messaging.annotations.Blocking;
import io.smallrye.common.annotation.Identifier;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.UUID;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.eclipse.microprofile.reactive.messaging.Incoming;

/** Keeps each ticket's service level for lists and the detail page, from {@code helpdesk.service-levels}. */
@ApplicationScoped
@InModule("tickets")
public class ServiceLevelEventsConsumer {

    private static final String CONSUMER = "tickets-service-level-events";

    private final ObjectMapper json;
    private final ProcessedEvents processed;
    private final RecordServiceLevelWarning recordWarning;

    ServiceLevelEventsConsumer(ObjectMapper json, @Identifier("tickets") ProcessedEvents processed, RecordServiceLevelWarning recordWarning) {
        this.json = json;
        this.processed = processed;
        this.recordWarning = recordWarning;
    }

    @Incoming("tickets-service-level-events")
    @Blocking
    @Retry(maxRetries = 3, delay = 1, delayUnit = ChronoUnit.SECONDS, abortOn = UnreadableEvent.class)
    public void on(String payload) {
        var event = read(payload);
        QuarkusTransaction.requiringNew().run(() -> {
            if (!processed.firstTime(CONSUMER, event.eventId())) {
                return;
            }
            switch (event) {
                case Warning e -> recordWarning.record(e.ticket(), e.status(), e.at(), Actor.forEvent("service-levels"));
                case Ignored _ -> { }
            }
        });
    }

    sealed interface ServiceLevelMessage {
        UUID eventId();
    }

    /** {@code DeadlineAtRisk} or {@code DeadlineMissed}, for either deadline. */
    record Warning(UUID eventId, TicketId ticket, ServiceLevelStatus status, Instant at) implements ServiceLevelMessage {}

    record Ignored(UUID eventId) implements ServiceLevelMessage {}

    ServiceLevelMessage read(String payload) {
        var event = IncomingEvent.parse(json, payload);
        if (event.is("DeadlineAtRisk", 1)) {
            return new Warning(event.eventId(), new TicketId(event.uuid("ticketId")), ServiceLevelStatus.AT_RISK,
                    event.occurredAt());
        }
        if (event.is("DeadlineMissed", 1)) {
            return new Warning(event.eventId(), new TicketId(event.uuid("ticketId")), ServiceLevelStatus.MISSED,
                    event.occurredAt());
        }
        return new Ignored(event.eventId());
    }
}
