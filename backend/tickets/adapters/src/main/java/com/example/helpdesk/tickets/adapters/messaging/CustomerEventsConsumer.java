package com.example.helpdesk.tickets.adapters.messaging;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.UserId;
import com.example.helpdesk.platform.messaging.IncomingEvent;
import com.example.helpdesk.platform.messaging.ProcessedEvents;
import com.example.helpdesk.platform.messaging.UnreadableEvent;
import com.example.helpdesk.platform.observability.InModule;
import com.example.helpdesk.tickets.application.EraseContact;
import com.example.helpdesk.tickets.application.RecordContract;
import com.example.helpdesk.tickets.domain.ContractLevel;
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

/** Keeps the copy of contract levels up to date, and erases contacts, from {@code helpdesk.customers}. */
@ApplicationScoped
@InModule("tickets")
public class CustomerEventsConsumer {

    private static final String CONSUMER = "tickets-customer-events";

    private final ObjectMapper json;
    private final ProcessedEvents processed;
    private final RecordContract recordContract;
    private final EraseContact eraseContact;

    CustomerEventsConsumer(ObjectMapper json, @Identifier("tickets") ProcessedEvents processed, RecordContract recordContract,
                           EraseContact eraseContact) {
        this.json = json;
        this.processed = processed;
        this.recordContract = recordContract;
        this.eraseContact = eraseContact;
    }

    @Incoming("tickets-customer-events")
    @Blocking
    @Retry(maxRetries = 3, delay = 1, delayUnit = ChronoUnit.SECONDS, abortOn = UnreadableEvent.class)
    public void on(String payload) {
        var event = read(payload);
        QuarkusTransaction.requiringNew().run(() -> {
            if (!processed.firstTime(CONSUMER, event.eventId())) {
                return;
            }
            var actor = Actor.forEvent("customers");
            switch (event) {
                case ContractChanged e -> recordContract.record(e.customer(), e.level(), e.changedAt(), actor);
                case ContactErased e -> eraseContact.erase(e.contact(), actor);
                case Ignored _ -> { }
            }
        });
    }

    /** The Tickets module's view of the customer events: only the fields it needs. */
    sealed interface CustomerMessage {
        UUID eventId();
    }

    record ContractChanged(UUID eventId, CustomerId customer, ContractLevel level, Instant changedAt)
            implements CustomerMessage {}

    record ContactErased(UUID eventId, UserId contact) implements CustomerMessage {}

    record Ignored(UUID eventId) implements CustomerMessage {}

    CustomerMessage read(String payload) {
        var event = IncomingEvent.parse(json, payload);
        try {
            if (event.is("ContractChanged", 1)) {
                return new ContractChanged(event.eventId(), new CustomerId(event.text("customerId")),
                        ContractLevel.valueOf(event.text("level")), event.occurredAt());
            }
            if (event.is("ContactErased", 1)) {
                return new ContactErased(event.eventId(), new UserId(event.text("contactId")));
            }
        } catch (IllegalArgumentException e) {
            throw new UnreadableEvent("Cannot read " + event.type() + " " + event.eventId(), e);
        }
        return new Ignored(event.eventId());
    }
}
