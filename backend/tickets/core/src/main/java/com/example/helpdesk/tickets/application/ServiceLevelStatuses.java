package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.tickets.domain.ServiceLevelStatus;
import java.time.Instant;

/** What the Service levels module reported about each ticket's deadlines. */
public interface ServiceLevelStatuses {
    ServiceLevelStatus of(TicketId ticket);
    void record(TicketId ticket, ServiceLevelStatus status, Instant at);
}
