package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.tickets.domain.TicketNumber;

/** Records who did what, in the same transaction as the change. */
public interface AuditTrail {
    void record(Actor actor, String action, TicketNumber ticket);
}
