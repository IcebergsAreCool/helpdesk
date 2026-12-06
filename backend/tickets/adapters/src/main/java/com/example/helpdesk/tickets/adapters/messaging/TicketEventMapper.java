package com.example.helpdesk.tickets.adapters.messaging;

import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.platform.messaging.OutboxEntry;
import com.example.helpdesk.platform.messaging.OutgoingEvents;
import com.example.helpdesk.tickets.adapters.messaging.TicketMessages.CustomerRepliedV1;
import com.example.helpdesk.tickets.adapters.messaging.TicketMessages.FirstResponseGivenV1;
import com.example.helpdesk.tickets.adapters.messaging.TicketMessages.TicketClosedV1;
import com.example.helpdesk.tickets.adapters.messaging.TicketMessages.TicketCreatedV1;
import com.example.helpdesk.tickets.adapters.messaging.TicketMessages.TicketReclassifiedV1;
import com.example.helpdesk.tickets.adapters.messaging.TicketMessages.TicketReopenedV1;
import com.example.helpdesk.tickets.adapters.messaging.TicketMessages.TicketResolvedV1;
import com.example.helpdesk.tickets.adapters.messaging.TicketMessages.TicketWaitingForCustomerV1;
import com.example.helpdesk.tickets.domain.CustomerReplied;
import com.example.helpdesk.tickets.domain.FirstResponseGiven;
import com.example.helpdesk.tickets.domain.TicketClosed;
import com.example.helpdesk.tickets.domain.TicketCreated;
import com.example.helpdesk.tickets.domain.TicketEvent;
import com.example.helpdesk.tickets.domain.TicketReclassified;
import com.example.helpdesk.tickets.domain.TicketReopened;
import com.example.helpdesk.tickets.domain.TicketResolved;
import com.example.helpdesk.tickets.domain.TicketWaitingForCustomer;
import java.time.Instant;

/**
 * Turns domain events into messages. There is no default branch: a new
 * domain event that nobody maps does not compile.
 */
public final class TicketEventMapper {

    public static final String TOPIC = "helpdesk.tickets";

    private final OutgoingEvents events;

    public TicketEventMapper(OutgoingEvents events) {
        this.events = events;
    }

    public OutboxEntry toEntry(TicketEvent event) {
        return switch (event) {
            case TicketCreated e -> entry(e.ticketId(), "TicketCreated", 1, e.createdAt(),
                    new TicketCreatedV1(e.ticketId().value(), e.number().value(), e.customerId().value(),
                            e.category().name(), e.priority().name()));
            case FirstResponseGiven e -> entry(e.ticketId(), "FirstResponseGiven", 1, e.givenAt(),
                    new FirstResponseGivenV1(e.ticketId().value(), e.by().value()));
            case TicketWaitingForCustomer e -> entry(e.ticketId(), "TicketWaitingForCustomer", 1, e.since(),
                    new TicketWaitingForCustomerV1(e.ticketId().value()));
            case CustomerReplied e -> entry(e.ticketId(), "CustomerReplied", 1, e.repliedAt(),
                    new CustomerRepliedV1(e.ticketId().value()));
            case TicketReclassified e -> entry(e.ticketId(), "TicketReclassified", 1, e.reclassifiedAt(),
                    new TicketReclassifiedV1(e.ticketId().value(), e.category().name(), e.priority().name(),
                            e.moveToTeam().map(TeamId::value).orElse(null)));
            case TicketResolved e -> entry(e.ticketId(), "TicketResolved", 1, e.resolvedAt(),
                    new TicketResolvedV1(e.ticketId().value(), e.customerId().value(), e.teamId().value(),
                            e.resolvedBy().value()));
            case TicketReopened e -> entry(e.ticketId(), "TicketReopened", 1, e.reopenedAt(),
                    new TicketReopenedV1(e.ticketId().value(), e.reason()));
            case TicketClosed e -> entry(e.ticketId(), "TicketClosed", 1, e.closedAt(),
                    new TicketClosedV1(e.ticketId().value()));
        };
    }

    private OutboxEntry entry(TicketId ticket, String type, int version, Instant occurredAt, Object data) {
        // the ticket's ID as key: all events of one ticket stay in order
        return events.entry(TOPIC, ticket.value().toString(), type, version, occurredAt, data);
    }
}
