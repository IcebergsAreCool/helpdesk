package com.example.helpdesk.tickets.application;

import static com.example.helpdesk.tickets.domain.TicketBuilder.aTicket;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.DirectUnitOfWork;
import com.example.helpdesk.kernel.MutableClock;
import com.example.helpdesk.tickets.domain.Closed;
import com.example.helpdesk.tickets.domain.Resolved;
import com.example.helpdesk.tickets.domain.TicketClosed;
import java.time.Duration;
import org.junit.jupiter.api.Test;

class CloseResolvedTicketsTest {

    private final MutableClock clock = MutableClock.at("2026-11-02T09:00:00Z");
    private final InMemoryTickets tickets = new InMemoryTickets();
    private final RecordingTicketEvents events = new RecordingTicketEvents();
    private final CloseResolvedTickets job = new CloseResolvedTicketsService(tickets, new InMemoryTicketQueries(tickets),
            events, new NoAuditTrail(), new DirectUnitOfWork(), clock);

    @Test
    void tickets_are_closed_once_they_can_no_longer_be_reopened() {
        var old = tickets.store(aTicket().resolvedAt(clock.instant().minus(Duration.ofDays(15))).build());
        var recent = tickets.store(aTicket().resolvedAt(clock.instant().minus(Duration.ofDays(2))).build());

        var closed = job.closeExpired();

        assertThat(closed).isEqualTo(1);
        assertThat(tickets.byNumber(old.number()).orElseThrow().state()).isInstanceOf(Closed.class);
        assertThat(tickets.byNumber(recent.number()).orElseThrow().state()).isInstanceOf(Resolved.class);
        assertThat(events.published()).singleElement().isInstanceOf(TicketClosed.class);
    }
}
