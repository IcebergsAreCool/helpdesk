package com.example.helpdesk.tickets.application;

import static com.example.helpdesk.kernel.ActorBuilder.aContact;
import static com.example.helpdesk.kernel.ActorBuilder.anAgent;
import static com.example.helpdesk.tickets.domain.TicketBuilder.aTicket;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.DirectUnitOfWork;
import com.example.helpdesk.kernel.MutableClock;
import com.example.helpdesk.tickets.application.ResolveTicketOutcome.Conflict;
import com.example.helpdesk.tickets.application.ResolveTicketOutcome.Done;
import com.example.helpdesk.tickets.application.ResolveTicketOutcome.NotAllowed;
import com.example.helpdesk.tickets.application.ResolveTicketOutcome.NotFound;
import com.example.helpdesk.tickets.application.ResolveTicketOutcome.NotOpen;
import com.example.helpdesk.tickets.application.ResolveTicketOutcome.Rejected;
import com.example.helpdesk.tickets.domain.TicketResolved;
import org.junit.jupiter.api.Test;

class ResolveTicketTest {

    private final MutableClock clock = MutableClock.at("2026-11-02T09:00:00Z");
    private final InMemoryTickets tickets = new InMemoryTickets();
    private final RecordingTicketEvents events = new RecordingTicketEvents();
    private final ResolveTicket resolveTicket = new ResolveTicketService(
            tickets, events, new TicketAccess(), new NoAuditTrail(), new DirectUnitOfWork(), clock);

    @Test
    void an_agent_of_the_assigned_team_resolves_the_ticket() {
        var ticket = tickets.store(aTicket().assignedTo("network", "agent-0815").build());

        var outcome = resolveTicket.resolve(
                new ResolveTicketCommand(ticket.number(), "Corrected the DNS entry.", ticket.version()),
                anAgent("agent-0815").inTeam("network").build());

        assertThat(outcome).isEqualTo(new Done(ticket.number(), ticket.version() + 1));
        assertThat(events.published()).singleElement().isInstanceOf(TicketResolved.class);
    }

    @Test
    void an_agent_of_another_team_may_not_resolve_the_ticket() {
        var ticket = tickets.store(aTicket().assignedTo("network", "agent-0815").build());

        var outcome = resolveTicket.resolve(
                new ResolveTicketCommand(ticket.number(), "Corrected the DNS entry.", ticket.version()),
                anAgent("agent-4711").inTeam("database").build());

        assertThat(outcome).isInstanceOf(NotAllowed.class);
        assertThat(events.published()).isEmpty();
    }

    @Test
    void a_contact_of_another_organization_does_not_even_learn_that_the_ticket_exists() {
        var ticket = tickets.store(aTicket().of("globex").assignedTo("network", "agent-0815").build());

        var outcome = resolveTicket.resolve(
                new ResolveTicketCommand(ticket.number(), "Fixed it myself.", ticket.version()),
                aContact("contact-1", "acme").build());

        assertThat(outcome).isEqualTo(new NotFound(ticket.number()));
    }

    @Test
    void a_solution_is_required() {
        var ticket = tickets.store(aTicket().assignedTo("network", "agent-0815").build());

        var outcome = resolveTicket.resolve(new ResolveTicketCommand(ticket.number(), "  ", ticket.version()),
                anAgent("agent-0815").inTeam("network").build());

        assertThat(outcome).isInstanceOfSatisfying(Rejected.class, rejected ->
                assertThat(rejected.violations()).extracting(v -> v.code()).containsExactly("solution.required"));
    }

    @Test
    void an_outdated_version_is_a_conflict() {
        var ticket = tickets.store(aTicket().assignedTo("network", "agent-0815").build());

        var outcome = resolveTicket.resolve(new ResolveTicketCommand(ticket.number(), "Fixed.", ticket.version() - 1),
                anAgent("agent-0815").inTeam("network").build());

        assertThat(outcome).isEqualTo(new Conflict(ticket.number()));
    }

    @Test
    void a_resolved_ticket_is_not_open() {
        var ticket = tickets.store(aTicket().resolvedAt(clock.instant()).build());

        var outcome = resolveTicket.resolve(new ResolveTicketCommand(ticket.number(), "Fixed.", ticket.version()),
                anAgent("agent-0815").inTeam("network").build());

        assertThat(outcome).isInstanceOf(NotOpen.class);
    }
}
