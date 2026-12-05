package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.ConcurrentChange;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.kernel.Violation;
import com.example.helpdesk.tickets.application.ResolveTicketOutcome.Conflict;
import com.example.helpdesk.tickets.application.ResolveTicketOutcome.Done;
import com.example.helpdesk.tickets.application.ResolveTicketOutcome.NotAllowed;
import com.example.helpdesk.tickets.application.ResolveTicketOutcome.NotFound;
import com.example.helpdesk.tickets.application.ResolveTicketOutcome.NotOpen;
import com.example.helpdesk.tickets.application.ResolveTicketOutcome.Rejected;
import com.example.helpdesk.tickets.domain.AttachmentLimitReached;
import com.example.helpdesk.tickets.domain.ReopenPeriodExpired;
import com.example.helpdesk.tickets.domain.SolutionRequired;
import com.example.helpdesk.tickets.domain.TicketNotAssigned;
import com.example.helpdesk.tickets.domain.TicketNotOpen;
import com.example.helpdesk.tickets.domain.TicketNotResolved;
import com.example.helpdesk.tickets.domain.TicketRuleBroken;
import java.time.Clock;
import java.util.List;

public final class ResolveTicketService implements ResolveTicket {

    private final Tickets tickets;
    private final TicketEvents events;
    private final TicketAccess access;
    private final AuditTrail audit;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public ResolveTicketService(Tickets tickets, TicketEvents events, TicketAccess access, AuditTrail audit,
                                UnitOfWork unitOfWork, Clock clock) {
        this.tickets = tickets;
        this.events = events;
        this.access = access;
        this.audit = audit;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    @Override
    public ResolveTicketOutcome resolve(ResolveTicketCommand command, Actor actor) {
        try {
            return unitOfWork.inTransaction(() -> {
                var found = tickets.byNumber(command.number())
                        .filter(ticket -> access.maySee(actor, ticket));
                if (found.isEmpty()) {
                    return new NotFound(command.number());
                }
                var ticket = found.get();
                if (!access.mayWorkOn(actor, ticket)) {
                    return new NotAllowed("Only an agent of the assigned team may resolve this ticket.");
                }
                if (ticket.version() != command.expectedVersion()) {
                    return new Conflict(ticket.number());
                }
                try {
                    ticket.resolve(command.solution(), actor.asAgent(), clock.instant());
                } catch (TicketRuleBroken broken) {
                    return switch (broken) {
                        case TicketNotOpen notOpen -> new NotOpen(notOpen.number(), notOpen.state());
                        case SolutionRequired _ -> new Rejected(List.of(new Violation("solution",
                                "solution.required", "A ticket can only be resolved with a solution.")));
                        case TicketNotAssigned _, TicketNotResolved _, ReopenPeriodExpired _,
                             AttachmentLimitReached _ ->
                                throw new IllegalStateException("Cannot happen when resolving", broken);
                    };
                }
                var version = tickets.update(ticket);
                events.publish(ticket.pullEvents());
                audit.record(actor, "ticket.resolved", ticket.number());
                return new Done(ticket.number(), version);
            });
        } catch (ConcurrentChange change) {
            return new Conflict(command.number());
        }
    }
}
