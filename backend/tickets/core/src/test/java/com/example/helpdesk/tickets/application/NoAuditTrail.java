package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.tickets.domain.TicketNumber;

/** An audit trail that records nothing, for tests that do not look at it. */
public final class NoAuditTrail implements AuditTrail {

    @Override
    public void record(Actor actor, String action, TicketNumber ticket) {
    }
}
