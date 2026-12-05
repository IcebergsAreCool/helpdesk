package com.example.helpdesk.tickets.application;

import static com.example.helpdesk.tickets.domain.TicketBuilder.aTicket;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.PageRequest;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.tickets.application.Visibility.OneOrganization;
import com.example.helpdesk.tickets.domain.Ticket;
import com.example.helpdesk.tickets.domain.TicketStatus;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/** What every implementation of {@link TicketQueries} must do. Each test uses organizations of its own. */
public abstract class TicketQueriesContract {

    protected abstract Tickets tickets();

    protected abstract TicketQueries queries();

    protected abstract <T> T inTransaction(Supplier<T> work);

    private static String anOrganization() {
        return "org-" + UUID.randomUUID().toString().substring(0, 8);
    }

    private Ticket stored(Ticket ticket) {
        inTransaction(() -> { tickets().add(ticket); return null; });
        return ticket;
    }

    @Test
    void a_list_for_one_organization_contains_no_other_organizations_tickets() {
        var mine = anOrganization();
        var theirs = anOrganization();
        var own = stored(aTicket().of(mine).build());
        stored(aTicket().of(theirs).build());

        var page = inTransaction(() -> queries().find(TicketFilter.all(),
                new OneOrganization(new CustomerId(mine)), PageRequest.first(50)));

        assertThat(page.items()).extracting(TicketSummary::number).containsExactly(own.number());
    }

    @Test
    void states_and_team_filter_the_list() {
        var organization = anOrganization();
        var assigned = stored(aTicket().of(organization).assignedTo("network", "agent-0815").build());
        stored(aTicket().of(organization).assignedTo("database", "agent-4711").build());
        stored(aTicket().of(organization).build());

        var page = inTransaction(() -> queries().find(
                new TicketFilter(Set.of(TicketStatus.ASSIGNED), Optional.of(new TeamId("network"))),
                new OneOrganization(new CustomerId(organization)), PageRequest.first(50)));

        assertThat(page.items()).extracting(TicketSummary::number).containsExactly(assigned.number());
    }

    @Test
    void pages_continue_after_the_cursor_without_gaps_or_doubles() {
        var organization = anOrganization();
        var created = new ArrayList<Ticket>();
        for (var i = 0; i < 5; i++) {
            created.add(stored(aTicket().of(organization).build()));
        }
        var visibility = new OneOrganization(new CustomerId(organization));

        var first = inTransaction(() -> queries().find(TicketFilter.all(), visibility, PageRequest.first(2)));
        var second = inTransaction(() -> queries().find(TicketFilter.all(), visibility, new PageRequest(first.next(), 2)));
        var third = inTransaction(() -> queries().find(TicketFilter.all(), visibility, new PageRequest(second.next(), 2)));

        var all = new ArrayList<TicketSummary>();
        all.addAll(first.items());
        all.addAll(second.items());
        all.addAll(third.items());
        assertThat(all).extracting(TicketSummary::number)
                .containsExactlyInAnyOrderElementsOf(created.stream().map(Ticket::number).toList());
        assertThat(third.next()).isEmpty();
    }

    @Test
    void resolved_tickets_are_found_once_their_resolution_is_old_enough() {
        var old = stored(aTicket().resolvedAt(Instant.parse("2020-01-01T09:00:00Z")).build());
        var recent = stored(aTicket().resolvedAt(Instant.parse("2020-01-20T09:00:00Z")).build());

        var due = inTransaction(() -> queries().resolvedBefore(Instant.parse("2020-01-10T00:00:00Z"), 1000));

        assertThat(due).contains(old.number()).doesNotContain(recent.number());
    }
}
