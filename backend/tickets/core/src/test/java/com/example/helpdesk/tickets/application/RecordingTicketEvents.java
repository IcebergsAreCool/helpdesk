package com.example.helpdesk.tickets.application;

import com.example.helpdesk.tickets.domain.TicketEvent;
import java.util.ArrayList;
import java.util.List;

/** Keeps the published events in a list. */
public final class RecordingTicketEvents implements TicketEvents {

    private final List<TicketEvent> published = new ArrayList<>();

    @Override
    public void publish(List<TicketEvent> events) {
        published.addAll(events);
    }

    public List<TicketEvent> published() {
        return List.copyOf(published);
    }
}
