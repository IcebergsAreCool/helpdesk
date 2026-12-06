package com.example.helpdesk.tickets.adapters.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.platform.messaging.OutgoingEvents;
import com.example.helpdesk.platform.messaging.testing.EventSchemas;
import com.example.helpdesk.tickets.domain.Category;
import com.example.helpdesk.tickets.domain.CustomerReplied;
import com.example.helpdesk.tickets.domain.FirstResponseGiven;
import com.example.helpdesk.tickets.domain.Priority;
import com.example.helpdesk.tickets.domain.TicketClosed;
import com.example.helpdesk.tickets.domain.TicketCreated;
import com.example.helpdesk.tickets.domain.TicketEvent;
import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketReclassified;
import com.example.helpdesk.tickets.domain.TicketReopened;
import com.example.helpdesk.tickets.domain.TicketResolved;
import com.example.helpdesk.tickets.domain.TicketWaitingForCustomer;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.io.IOException;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Every event that the Tickets module publishes must validate against its
 * JSON schema, which the schema registry checks for compatibility (Chapter 16).
 */
@QuarkusTest
class TicketEventSchemasTest {

    private static final TicketId TICKET = new TicketId(UUID.randomUUID());
    private static final Instant AT = Instant.parse("2026-11-02T09:00:00Z");

    @Inject
    ObjectMapper json;

    static List<TicketEvent> events() {
        return List.of(
                new TicketCreated(TICKET, new TicketNumber("HD-004711"), new CustomerId("acme"),
                        Category.NETWORK, Priority.HIGH, AT),
                new FirstResponseGiven(TICKET, new AgentId("agent-0815"), AT),
                new TicketWaitingForCustomer(TICKET, AT),
                new CustomerReplied(TICKET, AT),
                new TicketResolved(TICKET, new CustomerId("acme"), new TeamId("network"), new AgentId("agent-0815"), AT),
                new TicketReopened(TICKET, "Still broken", AT),
                new TicketClosed(TICKET, AT),
                new TicketReclassified(TICKET, Category.SOFTWARE, Priority.CRITICAL,
                        Optional.of(new TeamId("collaboration")), AT),
                new TicketReclassified(TICKET, Category.SOFTWARE, Priority.LOW, Optional.empty(), AT));
    }

    @ParameterizedTest
    @MethodSource("events")
    void the_event_validates_against_its_schema(TicketEvent event) throws IOException {
        var entry = new TicketEventMapper(new OutgoingEvents(json)).toEntry(event);

        assertThat(EventSchemas.violations(json, event, entry.payload())).as(entry.payload()).isEmpty();
    }
}
