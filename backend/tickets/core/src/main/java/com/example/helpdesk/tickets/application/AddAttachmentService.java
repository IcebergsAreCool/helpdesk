package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.ConcurrentChange;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.tickets.application.AddAttachmentOutcome.Added;
import com.example.helpdesk.tickets.application.AddAttachmentOutcome.Conflict;
import com.example.helpdesk.tickets.application.AddAttachmentOutcome.LimitReached;
import com.example.helpdesk.tickets.application.AddAttachmentOutcome.NotAllowed;
import com.example.helpdesk.tickets.application.AddAttachmentOutcome.NotFound;
import com.example.helpdesk.tickets.application.AddAttachmentOutcome.NotOpen;
import com.example.helpdesk.tickets.application.Attachments.IncomingFile;
import com.example.helpdesk.tickets.application.Attachments.StoredFile;
import com.example.helpdesk.tickets.domain.Attachment;
import com.example.helpdesk.tickets.domain.AttachmentLimitReached;
import com.example.helpdesk.tickets.domain.ReopenPeriodExpired;
import com.example.helpdesk.tickets.domain.SolutionRequired;
import com.example.helpdesk.tickets.domain.TicketNotAssigned;
import com.example.helpdesk.tickets.domain.TicketNotOpen;
import com.example.helpdesk.tickets.domain.TicketNotResolved;
import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketRuleBroken;
import java.time.Clock;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Checks the rules, stores the file, and only then adds its record to the
 * ticket. A crash between the two leaves a file without a record, which the
 * nightly clean-up of the storage removes; never a record without a file.
 */
public final class AddAttachmentService implements AddAttachment {

    private static final int ATTEMPTS = 3;

    private final Tickets tickets;
    private final Attachments attachments;
    private final TicketAccess access;
    private final AuditTrail audit;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public AddAttachmentService(Tickets tickets, Attachments attachments, TicketAccess access, AuditTrail audit,
                                UnitOfWork unitOfWork, Clock clock) {
        this.tickets = tickets;
        this.attachments = attachments;
        this.access = access;
        this.audit = audit;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    @Override
    public AddAttachmentOutcome add(TicketNumber number, IncomingFile file, Actor actor) {
        // A file does not depend on the version the user saw: when the ticket
        // changes in between, for example by its assignment, the file is added
        // again to the new version. It is stored only once.
        var stored = new AtomicReference<StoredFile>();
        try {
            return unitOfWork.inTransactionRetrying(ATTEMPTS, () -> {
                var found = tickets.byNumber(number).filter(ticket -> access.maySee(actor, ticket));
                if (found.isEmpty()) {
                    return new NotFound(number);
                }
                var ticket = found.get();
                if (!access.mayComment(actor, ticket)) {
                    return new NotAllowed("You may not add files to this ticket.");
                }
                try {
                    ticket.checkAttachmentAllowed();
                    var saved = stored.updateAndGet(done -> done != null ? done : attachments.store(ticket.id(), file));
                    ticket.attach(new Attachment(saved.key(), saved.name(), saved.type(), saved.size(),
                            saved.sha256(), actor.user(), clock.instant()));
                    var version = tickets.update(ticket);
                    audit.record(actor, "ticket.file-attached", ticket.number());
                    return new Added(ticket.number(), saved.key(), version);
                } catch (TicketRuleBroken broken) {
                    return switch (broken) {
                        case TicketNotOpen notOpen -> new NotOpen(notOpen.number(), notOpen.state());
                        case AttachmentLimitReached limit -> new LimitReached(limit.number(), limit.limit());
                        case TicketNotAssigned _, TicketNotResolved _, SolutionRequired _, ReopenPeriodExpired _ ->
                                throw new IllegalStateException("Cannot happen when attaching", broken);
                    };
                }
            });
        } catch (ConcurrentChange change) {
            return new Conflict(number);
        }
    }
}
