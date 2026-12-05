package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.tickets.domain.ServiceLevelStatus;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

public final class InMemoryServiceLevelStatuses implements ServiceLevelStatuses {

    private final Map<TicketId, ServiceLevelStatus> statuses = new HashMap<>();

    @Override
    public ServiceLevelStatus of(TicketId ticket) {
        return statuses.getOrDefault(ticket, ServiceLevelStatus.ON_TRACK);
    }

    @Override
    public void record(TicketId ticket, ServiceLevelStatus status, Instant at) {
        statuses.put(ticket, status);
    }
}
