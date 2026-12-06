package com.example.helpdesk.teams.adapters.messaging;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.platform.messaging.IncomingEvent;
import com.example.helpdesk.platform.messaging.ProcessedEvents;
import com.example.helpdesk.platform.messaging.UnreadableEvent;
import com.example.helpdesk.platform.observability.InModule;
import com.example.helpdesk.teams.application.AssignTicket;
import com.example.helpdesk.teams.application.ReassignTicket;
import com.example.helpdesk.teams.application.TrackWorkload;
import com.example.helpdesk.teams.domain.TicketToRoute;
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
import org.jboss.logging.Logger;

/** Routes new tickets, follows each agent's workload, and moves reclassified tickets, from {@code helpdesk.tickets}. */
@ApplicationScoped
@InModule("teams")
public class TicketEventsConsumer {

    private static final Logger LOG = Logger.getLogger(TicketEventsConsumer.class);
    private static final String CONSUMER = "teams-ticket-events";

    private final ObjectMapper json;
    private final ProcessedEvents processed;
    private final AssignTicket assignTicket;
    private final ReassignTicket reassignTicket;
    private final TrackWorkload workload;

    TicketEventsConsumer(ObjectMapper json, @Identifier("teams") ProcessedEvents processed, AssignTicket assignTicket,
                         ReassignTicket reassignTicket, TrackWorkload workload) {
        this.json = json;
        this.processed = processed;
        this.assignTicket = assignTicket;
        this.reassignTicket = reassignTicket;
        this.workload = workload;
    }

    @Incoming("teams-ticket-events")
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
                case TicketCreated e -> assignTicket.assign(
                        new TicketToRoute(e.ticket(), e.customer(), e.category()), e.createdAt(), actor);
                case TicketResolved e -> workload.ticketDone(e.ticket(), actor);
                case TicketReopened e -> workload.ticketReopened(e.ticket(), actor);
                case MoveRequested e -> {
                    var outcome = reassignTicket.reassign(e.ticket(), e.team(), null, actor);
                    LOG.infof("Moving ticket %s to team %s: %s", e.ticket(), e.team(),
                            outcome.getClass().getSimpleName());
                }
                case Ignored _ -> { }
            }
        });
    }

    sealed interface TicketMessage {
        UUID eventId();
    }

    record TicketCreated(UUID eventId, TicketId ticket, CustomerId customer, String category, Instant createdAt)
            implements TicketMessage {}

    record TicketResolved(UUID eventId, TicketId ticket) implements TicketMessage {}

    record TicketReopened(UUID eventId, TicketId ticket) implements TicketMessage {}

    /** A {@code TicketReclassified} that asks for another team. */
    record MoveRequested(UUID eventId, TicketId ticket, String team) implements TicketMessage {}

    record Ignored(UUID eventId) implements TicketMessage {}

    TicketMessage read(String payload) {
        var event = IncomingEvent.parse(json, payload);
        if (event.is("TicketCreated", 1)) {
            return new TicketCreated(event.eventId(), new TicketId(event.uuid("ticketId")),
                    new CustomerId(event.text("customerId")), event.text("category"), event.occurredAt());
        }
        if (event.is("TicketResolved", 1)) {
            return new TicketResolved(event.eventId(), new TicketId(event.uuid("ticketId")));
        }
        if (event.is("TicketReopened", 1)) {
            return new TicketReopened(event.eventId(), new TicketId(event.uuid("ticketId")));
        }
        if (event.is("TicketReclassified", 1)) {
            var team = event.optionalText("moveToTeam");
            if (team.isPresent()) {
                return new MoveRequested(event.eventId(), new TicketId(event.uuid("ticketId")), team.get());
            }
        }
        return new Ignored(event.eventId());
    }
}
