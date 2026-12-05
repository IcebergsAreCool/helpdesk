package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.ConcurrentChange;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.tickets.domain.Ticket;
import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketSnapshot;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;

/** Keeps tickets in a map, and counts versions like the database does. */
public final class InMemoryTickets implements Tickets {

    private final Map<TicketId, TicketSnapshot> stored = new LinkedHashMap<>();
    private final AtomicLong numbers = new AtomicLong(1);

    /** Stores a ticket that a builder created, and returns it as a use case would load it. */
    public Ticket store(Ticket ticket) {
        add(ticket);
        return byId(ticket.id()).orElseThrow();
    }

    @Override
    public TicketId nextId() {
        return new TicketId(UUID.randomUUID());
    }

    @Override
    public TicketNumber nextNumber() {
        return new TicketNumber("HD-%06d".formatted(numbers.getAndIncrement()));
    }

    @Override
    public Optional<Ticket> byNumber(TicketNumber number) {
        return stored.values().stream()
                .filter(snapshot -> snapshot.number().equals(number))
                .findFirst()
                .map(Ticket::restore);
    }

    @Override
    public Optional<Ticket> byId(TicketId id) {
        return Optional.ofNullable(stored.get(id)).map(Ticket::restore);
    }

    @Override
    public void add(Ticket ticket) {
        var snapshot = ticket.snapshot();
        if (stored.containsKey(snapshot.id()) || byNumber(snapshot.number()).isPresent()) {
            throw new IllegalStateException("Ticket " + snapshot.number() + " exists already");
        }
        stored.put(snapshot.id(), snapshot);
    }

    @Override
    public long update(Ticket ticket) {
        var snapshot = ticket.snapshot();
        var current = stored.get(snapshot.id());
        if (current == null || current.version() != snapshot.version()) {
            throw new ConcurrentChange();
        }
        if (withVersion(current, 0).equals(withVersion(snapshot, 0))) {
            return current.version();   // like Hibernate: no change, no new version
        }
        var version = current.version() + 1;
        stored.put(snapshot.id(), withVersion(snapshot, version));
        return version;
    }

    Collection<TicketSnapshot> all() {
        return List.copyOf(stored.values());
    }

    private static TicketSnapshot withVersion(TicketSnapshot s, long version) {
        return new TicketSnapshot(s.id(), s.number(), s.customer(), s.reporter(), s.createdAt(), s.title(),
                s.description(), s.category(), s.priority(), s.state(), s.responsible(), s.comments(),
                s.attachments(), version);
    }
}
