package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.ConcurrentChange;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.tickets.domain.Resolved;
import com.example.helpdesk.tickets.domain.Ticket;
import java.time.Clock;

public final class CloseResolvedTicketsService implements CloseResolvedTickets {

    private static final int BATCH = 100;
    private static final Actor JOB = Actor.forJob("close-resolved-tickets");

    private final Tickets tickets;
    private final TicketQueries queries;
    private final TicketEvents events;
    private final AuditTrail audit;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public CloseResolvedTicketsService(Tickets tickets, TicketQueries queries, TicketEvents events,
                                       AuditTrail audit, UnitOfWork unitOfWork, Clock clock) {
        this.tickets = tickets;
        this.queries = queries;
        this.events = events;
        this.audit = audit;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    @Override
    public int closeExpired() {
        var now = clock.instant();
        var due = unitOfWork.inTransaction(() -> queries.resolvedBefore(now.minus(Ticket.REOPEN_PERIOD), BATCH));
        var closed = 0;
        for (var number : due) {
            try {
                // one transaction per ticket: one aggregate, one transaction
                closed += unitOfWork.inTransaction(() -> tickets.byNumber(number)
                        .filter(ticket -> ticket.state() instanceof Resolved)
                        .map(ticket -> {
                            ticket.close(now);
                            tickets.update(ticket);
                            events.publish(ticket.pullEvents());
                            audit.record(JOB, "ticket.closed", ticket.number());
                            return 1;
                        })
                        .orElse(0));
            } catch (ConcurrentChange change) {
                // someone reopened it in the meantime; the next run looks again
            }
        }
        return closed;
    }
}
