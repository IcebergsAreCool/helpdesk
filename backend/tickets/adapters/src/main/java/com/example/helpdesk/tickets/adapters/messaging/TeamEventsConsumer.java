package com.example.helpdesk.tickets.adapters.messaging;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UserId;
import com.example.helpdesk.platform.messaging.IncomingEvent;
import com.example.helpdesk.platform.messaging.ProcessedEvents;
import com.example.helpdesk.platform.messaging.UnreadableEvent;
import com.example.helpdesk.platform.observability.InModule;
import com.example.helpdesk.tickets.application.RecordAssignment;
import com.example.helpdesk.tickets.application.RecordTeamMembership;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.smallrye.reactive.messaging.annotations.Blocking;
import io.smallrye.common.annotation.Identifier;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.eclipse.microprofile.reactive.messaging.Incoming;

/** Records assignments and keeps the copy of team memberships, from {@code helpdesk.teams}. */
@ApplicationScoped
@InModule("tickets")
public class TeamEventsConsumer {

    private static final String CONSUMER = "tickets-team-events";

    private final ObjectMapper json;
    private final ProcessedEvents processed;
    private final RecordAssignment recordAssignment;
    private final RecordTeamMembership recordMembership;

    TeamEventsConsumer(ObjectMapper json, @Identifier("tickets") ProcessedEvents processed, RecordAssignment recordAssignment,
                       RecordTeamMembership recordMembership) {
        this.json = json;
        this.processed = processed;
        this.recordAssignment = recordAssignment;
        this.recordMembership = recordMembership;
    }

    @Incoming("tickets-team-events")
    @Blocking
    @Retry(maxRetries = 3, delay = 1, delayUnit = ChronoUnit.SECONDS, abortOn = UnreadableEvent.class)
    public void on(String payload) {
        var event = read(payload);
        QuarkusTransaction.requiringNew().run(() -> {
            if (!processed.firstTime(CONSUMER, event.eventId())) {
                return;
            }
            var actor = Actor.forEvent("teams");
            switch (event) {
                case TicketAssigned e -> recordAssignment.record(e.ticket(), e.team(), e.agent(), actor);
                case TeamMembershipChanged e ->
                        recordMembership.record(e.team(), e.members(), e.customers(), e.changedAt(), actor);
                case Ignored _ -> { }
            }
        });
    }

    sealed interface TeamMessage {
        UUID eventId();
    }

    record TicketAssigned(UUID eventId, TicketId ticket, TeamId team, AgentId agent) implements TeamMessage {}

    record TeamMembershipChanged(UUID eventId, TeamId team, Set<UserId> members, Set<CustomerId> customers,
                                 Instant changedAt) implements TeamMessage {}

    record Ignored(UUID eventId) implements TeamMessage {}

    TeamMessage read(String payload) {
        var event = IncomingEvent.parse(json, payload);
        try {
            if (event.is("TicketAssigned", 1)) {
                return new TicketAssigned(event.eventId(), new TicketId(event.uuid("ticketId")),
                        new TeamId(event.text("teamId")), new AgentId(event.text("agentId")));
            }
            if (event.is("TeamMembershipChanged", 1)) {
                return new TeamMembershipChanged(event.eventId(), new TeamId(event.text("teamId")),
                        event.texts("members").stream().map(UserId::new).collect(Collectors.toSet()),
                        event.texts("customers").stream().map(CustomerId::new).collect(Collectors.toSet()),
                        event.occurredAt());
            }
        } catch (IllegalArgumentException e) {
            throw new UnreadableEvent("Cannot read " + event.type() + " " + event.eventId(), e);
        }
        return new Ignored(event.eventId());
    }
}
