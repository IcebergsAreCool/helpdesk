package com.example.helpdesk.servicelevels.adapters.messaging;

import com.example.helpdesk.platform.messaging.OutboxEntry;
import com.example.helpdesk.platform.messaging.OutgoingEvents;
import com.example.helpdesk.servicelevels.adapters.messaging.ServiceLevelMessages.DeadlineAtRiskV1;
import com.example.helpdesk.servicelevels.adapters.messaging.ServiceLevelMessages.DeadlineMissedV1;
import com.example.helpdesk.servicelevels.domain.DeadlineAtRisk;
import com.example.helpdesk.servicelevels.domain.DeadlineMissed;
import com.example.helpdesk.servicelevels.domain.ServiceLevelEvent;

public final class ServiceLevelEventMapper {

    public static final String TOPIC = "helpdesk.service-levels";

    private final OutgoingEvents events;

    public ServiceLevelEventMapper(OutgoingEvents events) {
        this.events = events;
    }

    public OutboxEntry toEntry(ServiceLevelEvent event) {
        return switch (event) {
            case DeadlineAtRisk e -> events.entry(TOPIC, e.ticket().value().toString(), "DeadlineAtRisk", 1, e.at(),
                    new DeadlineAtRiskV1(e.ticket().value(), e.deadline().name()));
            case DeadlineMissed e -> events.entry(TOPIC, e.ticket().value().toString(), "DeadlineMissed", 1, e.at(),
                    new DeadlineMissedV1(e.ticket().value(), e.deadline().name()));
        };
    }
}
