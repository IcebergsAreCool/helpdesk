package com.example.helpdesk.customers.adapters.messaging;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.customers.domain.ContactErased;
import com.example.helpdesk.customers.domain.Contract;
import com.example.helpdesk.customers.domain.ContractChanged;
import com.example.helpdesk.customers.domain.ContractLevel;
import com.example.helpdesk.customers.domain.CustomerEvent;
import com.example.helpdesk.customers.domain.Priority;
import com.example.helpdesk.customers.domain.SupportHours;
import com.example.helpdesk.customers.domain.Targets;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.UserId;
import com.example.helpdesk.platform.messaging.OutgoingEvents;
import com.example.helpdesk.platform.messaging.testing.EventSchemas;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Every event the Customers module publishes matches its schema (Chapter 16). */
@QuarkusTest
class CustomerEventSchemasTest {

    private static final Instant AT = Instant.parse("2026-11-02T09:00:00Z");

    @Inject
    ObjectMapper json;

    static List<CustomerEvent> events() {
        var hours = new SupportHours(ZoneId.of("Europe/Berlin"), LocalTime.of(8, 0), LocalTime.of(18, 0),
                Set.of(DayOfWeek.MONDAY, DayOfWeek.FRIDAY), Set.of(LocalDate.of(2026, 12, 24)));
        var contract = new Contract(ContractLevel.PREMIUM, hours, Map.of(
                Priority.CRITICAL, new Targets(Duration.ofMinutes(30), Duration.ofHours(4)),
                Priority.HIGH, new Targets(Duration.ofHours(2), Duration.ofHours(16)),
                Priority.NORMAL, new Targets(Duration.ofHours(4), Duration.ofHours(40)),
                Priority.LOW, new Targets(Duration.ofHours(8), Duration.ofHours(80))));
        return List.of(new ContractChanged(new CustomerId("acme"), contract, AT),
                new ContactErased(new CustomerId("acme"), new UserId("contact-acme"), AT));
    }

    @ParameterizedTest
    @MethodSource("events")
    void the_event_validates_against_its_schema(CustomerEvent event) throws Exception {
        var entry = new CustomerEventMapper(new OutgoingEvents(json)).toEntry(event);

        assertThat(EventSchemas.violations(json, event, entry.payload())).as(entry.payload()).isEmpty();
    }
}
