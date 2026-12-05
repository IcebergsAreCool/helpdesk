package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.tickets.domain.TicketNumber;
import java.util.ArrayList;
import java.util.List;

public final class RecordingAuditTrail implements AuditTrail {

    public record Entry(String user, String action, TicketNumber ticket) {}

    private final List<Entry> entries = new ArrayList<>();

    @Override
    public void record(Actor actor, String action, TicketNumber ticket) {
        entries.add(new Entry(actor.user().value(), action, ticket));
    }

    public List<Entry> entries() {
        return List.copyOf(entries);
    }
}
