package com.example.helpdesk.servicelevels.adapters.messaging;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.platform.messaging.IncomingEvent;
import com.example.helpdesk.platform.messaging.ProcessedEvents;
import com.example.helpdesk.platform.messaging.UnreadableEvent;
import com.example.helpdesk.platform.observability.InModule;
import com.example.helpdesk.servicelevels.application.RecordContractTerms;
import com.example.helpdesk.servicelevels.domain.BusinessHours;
import com.example.helpdesk.servicelevels.domain.ContractTerms;
import com.example.helpdesk.servicelevels.domain.Priority;
import com.example.helpdesk.servicelevels.domain.Targets;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.smallrye.common.annotation.Identifier;
import io.smallrye.reactive.messaging.annotations.Blocking;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.EnumMap;
import java.util.HashSet;
import java.util.UUID;
import org.eclipse.microprofile.faulttolerance.Retry;
import org.eclipse.microprofile.reactive.messaging.Incoming;

/** Keeps the copy of support hours and targets up to date, from {@code helpdesk.customers}. */
@ApplicationScoped
@InModule("service-levels")
public class CustomerEventsConsumer {

    private static final String CONSUMER = "service-levels-customer-events";

    private final ObjectMapper json;
    private final ProcessedEvents processed;
    private final RecordContractTerms recordTerms;

    CustomerEventsConsumer(ObjectMapper json, @Identifier("service-levels") ProcessedEvents processed,
                           RecordContractTerms recordTerms) {
        this.json = json;
        this.processed = processed;
        this.recordTerms = recordTerms;
    }

    @Incoming("service-levels-customer-events")
    @Blocking
    @Retry(maxRetries = 3, delay = 1, delayUnit = ChronoUnit.SECONDS, abortOn = UnreadableEvent.class)
    public void on(String payload) {
        var event = read(payload);
        QuarkusTransaction.requiringNew().run(() -> {
            if (!processed.firstTime(CONSUMER, event.eventId())) {
                return;
            }
            switch (event) {
                case ContractChanged e -> recordTerms.record(e.terms(), Actor.forEvent("customers"));
                case Ignored _ -> { }
            }
        });
    }

    sealed interface CustomerMessage {
        UUID eventId();
    }

    record ContractChanged(UUID eventId, ContractTerms terms) implements CustomerMessage {}

    record Ignored(UUID eventId) implements CustomerMessage {}

    CustomerMessage read(String payload) {
        var event = IncomingEvent.parse(json, payload);
        if (!event.is("ContractChanged", 1)) {
            return new Ignored(event.eventId());
        }
        try {
            JsonNode hours = event.node("supportHours");
            var workingDays = new HashSet<DayOfWeek>();
            hours.path("workingDays").forEach(day -> workingDays.add(DayOfWeek.valueOf(day.asText())));
            var holidays = new HashSet<LocalDate>();
            hours.path("holidays").forEach(day -> holidays.add(LocalDate.parse(day.asText())));
            var calendar = new BusinessHours(ZoneId.of(hours.path("zone").asText()),
                    LocalTime.parse(hours.path("opens").asText()), LocalTime.parse(hours.path("closes").asText()),
                    workingDays, holidays);
            var targets = new EnumMap<Priority, Targets>(Priority.class);
            event.node("targets").properties().forEach(entry -> targets.put(Priority.valueOf(entry.getKey()),
                    new Targets(Duration.parse(entry.getValue().path("response").asText()),
                            Duration.parse(entry.getValue().path("resolution").asText()))));
            return new ContractChanged(event.eventId(), new ContractTerms(new CustomerId(event.text("customerId")),
                    calendar, targets, event.occurredAt()));
        } catch (RuntimeException e) {
            throw new UnreadableEvent("Cannot read ContractChanged " + event.eventId(), e);
        }
    }
}
