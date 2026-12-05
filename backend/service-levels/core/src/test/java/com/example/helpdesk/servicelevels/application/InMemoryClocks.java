package com.example.helpdesk.servicelevels.application;

import com.example.helpdesk.kernel.ConcurrentChange;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.servicelevels.domain.ClockSnapshot;
import com.example.helpdesk.servicelevels.domain.ServiceLevelClock;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class InMemoryClocks implements Clocks {

    private final Map<TicketId, ClockSnapshot> stored = new LinkedHashMap<>();

    @Override
    public Optional<ServiceLevelClock> byTicket(TicketId ticket) {
        return Optional.ofNullable(stored.get(ticket)).map(ServiceLevelClock::restore);
    }

    @Override
    public void add(ServiceLevelClock clock) {
        stored.put(clock.ticket(), clock.snapshot());
    }

    @Override
    public long update(ServiceLevelClock clock) {
        var s = clock.snapshot();
        var current = stored.get(s.ticket());
        if (current == null || current.version() != s.version()) {
            throw new ConcurrentChange();
        }
        var version = s.version() + 1;
        stored.put(s.ticket(), new ClockSnapshot(s.ticket(), s.customer(), s.priority(), s.startedAt(), s.pauses(),
                s.respondedAt(), s.stoppedAt(), s.reported(), version));
        return version;
    }

    @Override
    public List<TicketId> running(int limit, Optional<TicketId> after) {
        return stored.values().stream()
                .filter(s -> s.stoppedAt().isEmpty())
                .map(ClockSnapshot::ticket)
                .sorted(Comparator.comparing(TicketId::value))
                .filter(id -> after.map(a -> id.value().compareTo(a.value()) > 0).orElse(true))
                .limit(limit)
                .toList();
    }

    public int count() {
        return stored.size();
    }
}
