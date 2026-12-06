package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.ConcurrentChange;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.kernel.Values;
import com.example.helpdesk.kernel.Violation;
import com.example.helpdesk.tickets.application.AddCommentOutcome.Added;
import com.example.helpdesk.tickets.application.AddCommentOutcome.Conflict;
import com.example.helpdesk.tickets.application.AddCommentOutcome.NotAllowed;
import com.example.helpdesk.tickets.application.AddCommentOutcome.NotFound;
import com.example.helpdesk.tickets.application.AddCommentOutcome.NotOpen;
import com.example.helpdesk.tickets.application.AddCommentOutcome.Rejected;
import com.example.helpdesk.tickets.domain.AttachmentLimitReached;
import com.example.helpdesk.tickets.domain.AuthorKind;
import com.example.helpdesk.tickets.domain.Comment;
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

public final class AddCommentService implements AddComment {

    private static final int ATTEMPTS = 3;

    private final Tickets tickets;
    private final TicketEvents events;
    private final TicketAccess access;
    private final AuditTrail audit;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public AddCommentService(Tickets tickets, TicketEvents events, TicketAccess access, AuditTrail audit,
                             UnitOfWork unitOfWork, Clock clock) {
        this.tickets = tickets;
        this.events = events;
        this.access = access;
        this.audit = audit;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    @Override
    public AddCommentOutcome add(AddCommentCommand command, Actor actor) {
        var violations = new ArrayList<Violation>();
        var text = Values.parse("text", command.text(), CommentText::new, violations);
        if (command.internal() && !actor.isStaff()) {
            violations.add(new Violation("internal", "comment.internal-by-customer",
                    "A customer's comment is never internal."));
        }
        // A comment does not depend on the version the user saw: when the ticket
        // changes in between, for example by its assignment, it is added again.
        try {
            return unitOfWork.inTransactionRetrying(ATTEMPTS, () -> {
                var found = tickets.byNumber(command.number())
                        .filter(ticket -> access.maySee(actor, ticket));
                if (found.isEmpty()) {
                    return new NotFound(command.number());
                }
                var ticket = found.get();
                if (!access.mayComment(actor, ticket)) {
                    return new NotAllowed("You may not comment on this ticket.");
                }
                if (command.waitForCustomer() && !access.mayWorkOn(actor, ticket)) {
                    return new NotAllowed("Only an agent of the assigned team may wait for the customer.");
                }
                if (!violations.isEmpty()) {
                    return new Rejected(List.copyOf(violations));
                }
                var now = clock.instant();
                var kind = actor.isStaff() ? AuthorKind.AGENT : AuthorKind.CUSTOMER;
                try {
                    ticket.addComment(new Comment(actor.user(), kind, text.orElseThrow(), now, command.internal()));
                    if (command.waitForCustomer()) {
                        ticket.waitForCustomer(now);
                    }
                } catch (TicketRuleBroken broken) {
                    return switch (broken) {
                        case TicketNotOpen notOpen -> new NotOpen(notOpen.number(), notOpen.state());
                        case TicketNotAssigned _ -> new Rejected(List.of(new Violation("waitForCustomer",
                                "ticket.not-assigned", "A ticket waits for the customer only once it is assigned.")));
                        case TicketNotResolved _, SolutionRequired _, ReopenPeriodExpired _,
                             AttachmentLimitReached _ ->
                                throw new IllegalStateException("Cannot happen when commenting", broken);
                    };
                }
                var version = tickets.update(ticket);
                events.publish(ticket.pullEvents());
                audit.record(actor, command.internal() ? "ticket.commented-internally" : "ticket.commented",
                        ticket.number());
                return new Added(ticket.number(), version);
            });
        } catch (ConcurrentChange change) {
            return new Conflict(command.number());
        }
    }
}
