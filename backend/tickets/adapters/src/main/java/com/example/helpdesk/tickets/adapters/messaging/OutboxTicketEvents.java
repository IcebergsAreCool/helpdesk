package com.example.helpdesk.tickets.adapters.messaging;

import com.example.helpdesk.platform.messaging.Outbox;
import com.example.helpdesk.tickets.application.TicketEvents;
import com.example.helpdesk.tickets.domain.TicketEvent;
import java.util.List;

/**
 * Does not talk to Kafka at all: writes each event into the module's outbox,
 * in the use case's transaction. The relay publishes it later.
 */
public final class OutboxTicketEvents implements TicketEvents {

    private final Outbox outbox;
    private final TicketEventMapper mapper;

    public OutboxTicketEvents(Outbox outbox, TicketEventMapper mapper) {
        this.outbox = outbox;
        this.mapper = mapper;
    }

    @Override
    public void publish(List<TicketEvent> events) {
        events.stream().map(mapper::toEntry).forEach(outbox::add);
    }
}
