package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.tickets.domain.ServiceLevelStatus;
import java.time.Instant;

/** Remembers that a deadline is at risk or missed, for lists and the detail page. */
public interface RecordServiceLevelWarning {
    void record(TicketId ticket, ServiceLevelStatus status, Instant at, Actor actor);
}
