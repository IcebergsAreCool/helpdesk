package com.example.helpdesk.tickets.adapters.persistence;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.Page;
import com.example.helpdesk.kernel.PageRequest;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.tickets.application.TicketFilter;
import com.example.helpdesk.tickets.application.TicketQueries;
import com.example.helpdesk.tickets.application.TicketSummary;
import com.example.helpdesk.tickets.application.Visibility;
import com.example.helpdesk.tickets.application.Visibility.AllOrganizations;
import com.example.helpdesk.tickets.application.Visibility.OneOrganization;
import com.example.helpdesk.tickets.domain.Category;
import com.example.helpdesk.tickets.domain.Priority;
import com.example.helpdesk.tickets.domain.ServiceLevelStatus;
import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketStatus;
import jakarta.enterprise.context.ApplicationScoped;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Lists of tickets, newest first, with keyset pagination: the cursor holds the
 * creation time and ID of the last ticket on the page, and the next page
 * continues after it.
 */
@ApplicationScoped
class JpaTicketQueries implements TicketQueries {

    @Override
    public Page<TicketSummary> find(TicketFilter filter, Visibility visibility, PageRequest page) {
        var conditions = new ArrayList<String>();
        var parameters = new HashMap<String, Object>();

        switch (visibility) {
            case OneOrganization(CustomerId customer) -> {
                conditions.add("t.customerId = :customer");
                parameters.put("customer", customer.value());
            }
            case AllOrganizations _ -> { }
        }
        if (!filter.states().isEmpty()) {
            conditions.add("t.state in :states");
            parameters.put("states", filter.stateNames());
        }
        filter.team().ifPresent(team -> {
            conditions.add("t.teamId = :team");
            parameters.put("team", team.value());
        });
        page.after().flatMap(Cursor::parse).ifPresent(cursor -> {
            conditions.add("(t.createdAt < :at or (t.createdAt = :at and t.id < :id))");
            parameters.put("at", cursor.createdAt());
            parameters.put("id", cursor.id());
        });

        var where = conditions.isEmpty() ? "" : " where " + String.join(" and ", conditions);
        var query = TicketEntity.getEntityManager().createQuery("""
                select t, s.status from TicketEntity t
                left join ServiceLevelStatusEntity s on s.ticketId = t.id""" + where
                + " order by t.createdAt desc, t.id desc", Object[].class);
        parameters.forEach(query::setParameter);
        var rows = query.setMaxResults(page.size() + 1).getResultList();

        var items = rows.stream().limit(page.size())
                .map(row -> summary((TicketEntity) row[0], (String) row[1]))
                .toList();
        Optional<String> next = Optional.empty();
        if (rows.size() > page.size()) {
            var last = (TicketEntity) rows.get(page.size() - 1)[0];
            next = Optional.of(new Cursor(last.createdAt, last.id).encode());
        }
        return new Page<>(items, next);
    }

    @Override
    public List<TicketNumber> resolvedBefore(Instant time, int limit) {
        return TicketEntity.getEntityManager().createQuery("""
                        select t.number from TicketEntity t
                        where t.state = 'RESOLVED' and t.resolvedAt < :time
                        order by t.resolvedAt""", String.class)
                .setParameter("time", time)
                .setMaxResults(limit)
                .getResultList().stream()
                .map(TicketNumber::new)
                .toList();
    }

    private static TicketSummary summary(TicketEntity t, String serviceLevel) {
        return new TicketSummary(new TicketNumber(t.number), t.title, Category.valueOf(t.category),
                Priority.valueOf(t.priority), TicketStatus.valueOf(t.state), new CustomerId(t.customerId),
                Optional.ofNullable(t.teamId).map(TeamId::new), Optional.ofNullable(t.agentId).map(AgentId::new),
                t.createdAt, serviceLevel == null ? ServiceLevelStatus.ON_TRACK : ServiceLevelStatus.valueOf(serviceLevel));
    }

    /** Opaque to the client: Base64 of the creation time and the ID. */
    record Cursor(Instant createdAt, UUID id) {

        String encode() {
            var text = createdAt + "|" + id;
            return Base64.getUrlEncoder().withoutPadding().encodeToString(text.getBytes(StandardCharsets.UTF_8));
        }

        /** A cursor that cannot be read starts from the beginning. */
        static Optional<Cursor> parse(String value) {
            try {
                var text = new String(Base64.getUrlDecoder().decode(value), StandardCharsets.UTF_8);
                var parts = text.split("\\|", 2);
                return Optional.of(new Cursor(Instant.parse(parts[0]), UUID.fromString(parts[1])));
            } catch (RuntimeException e) {
                return Optional.empty();
            }
        }
    }
}
