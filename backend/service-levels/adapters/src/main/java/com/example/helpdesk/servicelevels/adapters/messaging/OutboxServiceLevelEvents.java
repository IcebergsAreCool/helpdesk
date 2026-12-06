package com.example.helpdesk.servicelevels.adapters.messaging;

import com.example.helpdesk.platform.messaging.Outbox;
import com.example.helpdesk.servicelevels.application.ServiceLevelEvents;
import com.example.helpdesk.servicelevels.domain.DeadlineAtRisk;
import com.example.helpdesk.servicelevels.domain.DeadlineMissed;
import com.example.helpdesk.servicelevels.domain.ServiceLevelEvent;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.List;

/** Writes the warnings to the outbox, and counts them for the dashboard. */
public final class OutboxServiceLevelEvents implements ServiceLevelEvents {

    private final Outbox outbox;
    private final ServiceLevelEventMapper mapper;
    private final MeterRegistry registry;

    public OutboxServiceLevelEvents(Outbox outbox, ServiceLevelEventMapper mapper, MeterRegistry registry) {
        this.outbox = outbox;
        this.mapper = mapper;
        this.registry = registry;
    }

    @Override
    public void publish(List<ServiceLevelEvent> events) {
        for (var event : events) {
            outbox.add(mapper.toEntry(event));
            var kind = switch (event) {
                case DeadlineAtRisk _ -> "at-risk";
                case DeadlineMissed _ -> "missed";
            };
            registry.counter("helpdesk.deadlines", "kind", kind).increment();
        }
    }
}
