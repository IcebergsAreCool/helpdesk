package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.ConcurrentChange;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.kernel.Values;
import com.example.helpdesk.kernel.Violation;
import com.example.helpdesk.tickets.application.ReopenTicketOutcome.Conflict;
import com.example.helpdesk.tickets.application.ReopenTicketOutcome.Done;
import com.example.helpdesk.tickets.application.ReopenTicketOutcome.NotAllowed;
import com.example.helpdesk.tickets.application.ReopenTicketOutcome.NotFound;
import com.example.helpdesk.tickets.application.ReopenTicketOutcome.NotResolved;
import com.example.helpdesk.tickets.application.ReopenTicketOutcome.PeriodExpired;
import com.example.helpdesk.tickets.application.ReopenTicketOutcome.Rejected;
import com.example.helpdesk.tickets.domain.AttachmentLimitReached;
import com.example.helpdesk.tickets.domain.CommentText;
import com.example.helpdesk.tickets.domain.ReopenPeriodExpired;
import com.example.helpdesk.tickets.domain.SolutionRequired;
import com.example.helpdesk.tickets.domain.TicketNotAssigned;
import com.example.helpdesk.tickets.domain.TicketNotOpen;
import com.example.helpdesk.tickets.domain.TicketNotResolved;
import com.example.helpdesk.tickets.domain.TicketRuleBroken;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;

public final class ReopenTicketService implements ReopenTicket {

    private final Tickets tickets;
    private final TicketEvents events;
    private final TicketAccess access;
    private final AuditTrail audit;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public ReopenTicketService(Tickets tickets, TicketEvents events, TicketAccess access, AuditTrail audit,
                               UnitOfWork unitOfWork, Clock clock) {
        this.tickets = tickets;
        this.events = events;
        this.access = access;
        this.audit = audit;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    @Override
    public ReopenTicketOutcome reopen(ReopenTicketCommand command, Actor actor) {
        var violations = new ArrayList<Violation>();
        var reason = Values.parse("reason", command.reason(), CommentText::new, violations);
        try {
            return unitOfWork.inTransaction(() -> {
                var found = tickets.byNumber(command.number())
                        .filter(ticket -> access.maySee(actor, ticket));
                if (found.isEmpty()) {
                    return new NotFound(command.number());
                }
                var ticket = found.get();
                if (!access.mayReopen(actor, ticket)) {
                    return new NotAllowed("You may not reopen this ticket.");
                }
                if (ticket.version() != command.expectedVersion()) {
                    return new Conflict(ticket.number());
                }
                if (!violations.isEmpty()) {
                    return new Rejected(List.copyOf(violations));
                }
                try {
                    ticket.reopen(clock.instant(), reason.orElseThrow().value());
                } catch (TicketRuleBroken broken) {
                    return switch (broken) {
                        case TicketNotResolved notResolved -> new NotResolved(notResolved.number(), notResolved.state());
                        case ReopenPeriodExpired expired -> new PeriodExpired(expired.number(), expired.deadline());
                        case TicketNotOpen _, TicketNotAssigned _, SolutionRequired _, AttachmentLimitReached _ ->
                                throw new IllegalStateException("Cannot happen when reopening", broken);
                    };
                }
                var version = tickets.update(ticket);
                events.publish(ticket.pullEvents());
                audit.record(actor, "ticket.reopened", ticket.number());
                return new Done(ticket.number(), version);
            });
        } catch (ConcurrentChange change) {
            return new Conflict(command.number());
        }
    }
}
