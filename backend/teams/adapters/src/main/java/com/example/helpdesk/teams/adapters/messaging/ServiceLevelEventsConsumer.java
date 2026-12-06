package com.example.helpdesk.teams.adapters.messaging;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.platform.messaging.IncomingEvent;
import com.example.helpdesk.platform.messaging.ProcessedEvents;
import com.example.helpdesk.platform.messaging.UnreadableEvent;
import com.example.helpdesk.platform.observability.InModule;
import com.example.helpdesk.teams.application.RecordEscalation;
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

/** Records escalations for team leads, from {@code helpdesk.service-levels}. */
@ApplicationScoped
@InModule("teams")
public class ServiceLevelEventsConsumer {

    private static final String CONSUMER = "teams-service-level-events";

    private final ObjectMapper json;
    private final ProcessedEvents processed;
    private final RecordEscalation recordEscalation;

    ServiceLevelEventsConsumer(ObjectMapper json, @Identifier("teams") ProcessedEvents processed,
                               RecordEscalation recordEscalation) {
        this.json = json;
        this.processed = processed;
        this.recordEscalation = recordEscalation;
    }

    @Incoming("teams-service-level-events")
    @Blocking
    @Retry(maxRetries = 3, delay = 1, delayUnit = ChronoUnit.SECONDS, abortOn = UnreadableEvent.class)
    public void on(String payload) {
        var event = read(payload);
        QuarkusTransaction.requiringNew().run(() -> {
            if (!processed.firstTime(CONSUMER, event.eventId())) {
                return;
            }
            switch (event) {
                case Warning e -> recordEscalation.record(e.ticket(), e.deadline(), e.missed(), e.at(),
                        Actor.forEvent("service-levels"));
                case Ignored _ -> { }
            }
        });
    }

    sealed interface ServiceLevelMessage {
        UUID eventId();
    }

    record Warning(UUID eventId, TicketId ticket, String deadline, boolean missed, Instant at)
            implements ServiceLevelMessage {}

    record Ignored(UUID eventId) implements ServiceLevelMessage {}

    ServiceLevelMessage read(String payload) {
        var event = IncomingEvent.parse(json, payload);
        if (event.is("DeadlineAtRisk", 1) || event.is("DeadlineMissed", 1)) {
            return new Warning(event.eventId(), new TicketId(event.uuid("ticketId")), event.text("deadline"),
                    event.type().equals("DeadlineMissed"), event.occurredAt());
        }
        return new Ignored(event.eventId());
    }
}
