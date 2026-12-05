package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.Page;
import com.example.helpdesk.kernel.PageRequest;
import com.example.helpdesk.tickets.application.Visibility.AllOrganizations;
import com.example.helpdesk.tickets.application.Visibility.OneOrganization;
import com.example.helpdesk.tickets.domain.Assigned;
import com.example.helpdesk.tickets.domain.Resolved;
import com.example.helpdesk.tickets.domain.ServiceLevelStatus;
import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketSnapshot;
import com.example.helpdesk.tickets.domain.TicketStatus;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;

/** Lists over the tickets of an {@link InMemoryTickets}, newest first, with the number as cursor. */
public final class InMemoryTicketQueries implements TicketQueries {

    private static final Comparator<TicketSnapshot> NEWEST_FIRST =
            Comparator.comparing(TicketSnapshot::createdAt).thenComparing(s -> s.number().value()).reversed();

    private final InMemoryTickets tickets;

    public InMemoryTicketQueries(InMemoryTickets tickets) {
        this.tickets = tickets;
    }

    @Override
    public Page<TicketSummary> find(TicketFilter filter, Visibility visibility, PageRequest page) {
        Predicate<TicketSnapshot> visible = switch (visibility) {
            case OneOrganization(CustomerId customer) -> snapshot -> snapshot.customer().equals(customer);
            case AllOrganizations _ -> snapshot -> true;
        };
        var sorted = tickets.all().stream()
                .filter(visible)
                .filter(s -> filter.states().isEmpty() || filter.states().contains(TicketStatus.of(s.state())))
                .filter(s -> filter.team().isEmpty() || s.responsible().map(Assigned::team).equals(filter.team()))
                .sorted(NEWEST_FIRST)
                .toList();
        var start = page.after()
                .map(cursor -> indexOf(sorted, cursor) + 1)
                .orElse(0);
        var items = sorted.stream().skip(start).limit(page.size()).toList();
        var more = start + items.size() < sorted.size();
        return new Page<>(items.stream().map(InMemoryTicketQueries::summary).toList(),
                more ? Optional.of(items.getLast().number().value()) : Optional.empty());
    }

    @Override
    public List<TicketNumber> resolvedBefore(Instant time, int limit) {
        return tickets.all().stream()
                .filter(s -> s.state() instanceof Resolved(Instant at, String _) && at.isBefore(time))
                .map(TicketSnapshot::number)
                .limit(limit)
                .toList();
    }

    private static int indexOf(List<TicketSnapshot> sorted, String cursor) {
        for (var i = 0; i < sorted.size(); i++) {
            if (sorted.get(i).number().value().equals(cursor)) {
                return i;
            }
        }
        return sorted.size();
    }

    private static TicketSummary summary(TicketSnapshot s) {
        return new TicketSummary(s.number(), s.title().value(), s.category(), s.priority(),
                TicketStatus.of(s.state()), s.customer(), s.responsible().map(Assigned::team),
                s.responsible().map(Assigned::agent), s.createdAt(), ServiceLevelStatus.ON_TRACK);
    }
}
