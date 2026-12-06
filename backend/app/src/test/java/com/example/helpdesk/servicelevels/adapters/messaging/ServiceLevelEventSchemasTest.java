package com.example.helpdesk.servicelevels.adapters.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.platform.messaging.OutgoingEvents;
import com.example.helpdesk.platform.messaging.testing.EventSchemas;
import com.example.helpdesk.servicelevels.domain.Deadline;
import com.example.helpdesk.servicelevels.domain.DeadlineAtRisk;
import com.example.helpdesk.servicelevels.domain.DeadlineMissed;
import com.example.helpdesk.servicelevels.domain.ServiceLevelEvent;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Every event the Service levels module publishes matches its schema (Chapter 16). */
@QuarkusTest
class ServiceLevelEventSchemasTest {

    private static final TicketId TICKET = new TicketId(UUID.randomUUID());
    private static final Instant AT = Instant.parse("2026-11-02T09:00:00Z");

    @Inject
    ObjectMapper json;

    static List<ServiceLevelEvent> events() {
        return List.of(new DeadlineAtRisk(TICKET, Deadline.RESPONSE, AT), new DeadlineMissed(TICKET, Deadline.RESOLUTION, AT));
    }

    @ParameterizedTest
    @MethodSource("events")
    void the_event_validates_against_its_schema(ServiceLevelEvent event) throws Exception {
        var entry = new ServiceLevelEventMapper(new OutgoingEvents(json)).toEntry(event);

        assertThat(EventSchemas.violations(json, event, entry.payload())).as(entry.payload()).isEmpty();
    }
}
