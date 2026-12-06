package com.example.helpdesk.teams.adapters.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.platform.messaging.OutgoingEvents;
import com.example.helpdesk.platform.messaging.testing.EventSchemas;
import com.example.helpdesk.teams.domain.TeamEvent;
import com.example.helpdesk.teams.domain.TeamMembershipChanged;
import com.example.helpdesk.teams.domain.TicketAssigned;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Every event the Teams module publishes matches its schema (Chapter 16). */
@QuarkusTest
class TeamEventSchemasTest {

    private static final Instant AT = Instant.parse("2026-11-02T09:00:00Z");

    @Inject
    ObjectMapper json;

    static List<TeamEvent> events() {
        return List.of(
                new TicketAssigned(new TicketId(UUID.randomUUID()), new TeamId("network"), new AgentId("agent-0815"), AT),
                new TeamMembershipChanged(new TeamId("network"), Set.of(new AgentId("agent-0815")),
                        Set.of(new CustomerId("acme")), AT),
                new TeamMembershipChanged(new TeamId("first-level"), Set.of(), Set.of(), AT));
    }

    @ParameterizedTest
    @MethodSource("events")
    void the_event_validates_against_its_schema(TeamEvent event) throws Exception {
        var entry = new TeamEventMapper(new OutgoingEvents(json)).toEntry(event);

        assertThat(EventSchemas.violations(json, event, entry.payload())).as(entry.payload()).isEmpty();
    }
}
