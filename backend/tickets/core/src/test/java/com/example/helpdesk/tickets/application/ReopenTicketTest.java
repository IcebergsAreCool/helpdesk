package com.example.helpdesk.tickets.application;

import static com.example.helpdesk.kernel.ActorBuilder.aContact;
import static com.example.helpdesk.kernel.ActorBuilder.anAgent;
import static com.example.helpdesk.tickets.domain.TicketBuilder.aTicket;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.DirectUnitOfWork;
import com.example.helpdesk.kernel.MutableClock;
import com.example.helpdesk.tickets.application.ReopenTicketOutcome.Done;
import com.example.helpdesk.tickets.application.ReopenTicketOutcome.NotAllowed;
import com.example.helpdesk.tickets.application.ReopenTicketOutcome.PeriodExpired;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class ReopenTicketTest {

    private final MutableClock clock = MutableClock.at("2026-11-02T09:00:00Z");
    private final InMemoryTickets tickets = new InMemoryTickets();
    private final ReopenTicket reopenTicket = new ReopenTicketService(tickets, new RecordingTicketEvents(),
            new TicketAccess(), new NoAuditTrail(), new DirectUnitOfWork(), clock);

    @Test
    void the_contact_reopens_a_ticket_within_14_days() {
        var ticket = tickets.store(aTicket().of("acme").resolvedAt(clock.instant()).build());
        clock.advance(Duration.ofDays(3));

        var outcome = reopenTicket.reopen(new ReopenTicketCommand(ticket.number(), "Still broken", ticket.version()),
                aContact("contact-1", "acme").build());

        assertThat(outcome).isInstanceOf(Done.class);
    }

    @Test
    void after_14_days_the_period_has_expired() {
        var ticket = tickets.store(aTicket().of("acme").resolvedAt(clock.instant()).build());
        clock.advance(Duration.ofDays(15));

        var outcome = reopenTicket.reopen(new ReopenTicketCommand(ticket.number(), "Still broken", ticket.version()),
                aContact("contact-1", "acme").build());

        assertThat(outcome).isInstanceOf(PeriodExpired.class);
    }

    @Test
    void agents_do_not_reopen_tickets() {
        var ticket = tickets.store(aTicket().resolvedAt(clock.instant()).build());

        var outcome = reopenTicket.reopen(new ReopenTicketCommand(ticket.number(), "Not done", ticket.version()),
                anAgent("agent-0815").inTeam("network").build());

        assertThat(outcome).isInstanceOf(NotAllowed.class);
    }
}
