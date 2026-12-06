package com.example.helpdesk.customers.adapters.messaging;

import com.example.helpdesk.customers.application.CustomerEvents;
import com.example.helpdesk.customers.domain.CustomerEvent;
import com.example.helpdesk.platform.messaging.Outbox;
import java.util.List;

public final class OutboxCustomerEvents implements CustomerEvents {

    private final Outbox outbox;
    private final CustomerEventMapper mapper;

    public OutboxCustomerEvents(Outbox outbox, CustomerEventMapper mapper) {
        this.outbox = outbox;
        this.mapper = mapper;
    }

    @Override
    public void publish(List<CustomerEvent> events) {
        events.stream().map(mapper::toEntry).forEach(outbox::add);
    }
}
