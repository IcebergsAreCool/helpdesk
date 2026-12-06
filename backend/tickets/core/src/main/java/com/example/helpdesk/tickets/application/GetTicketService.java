package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.InvalidValue;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.tickets.application.GetTicketOutcome.Found;
import com.example.helpdesk.tickets.application.GetTicketOutcome.NotFound;
import com.example.helpdesk.tickets.domain.Assigned;
import com.example.helpdesk.tickets.domain.Closed;
import com.example.helpdesk.tickets.domain.New;
import com.example.helpdesk.tickets.domain.Resolved;
import com.example.helpdesk.tickets.domain.Ticket;
import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketStatus;
import com.example.helpdesk.tickets.domain.TriageSuggestion;
import com.example.helpdesk.tickets.domain.WaitingForCustomer;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

public final class GetTicketService implements GetTicket {

    private final Tickets tickets;
    private final TriageSuggestions suggestions;
    private final ServiceLevelStatuses serviceLevels;
    private final TicketAccess access;
    private final AuditTrail audit;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public GetTicketService(Tickets tickets, TriageSuggestions suggestions, ServiceLevelStatuses serviceLevels,
                            TicketAccess access, AuditTrail audit, UnitOfWork unitOfWork, Clock clock) {
        this.tickets = tickets;
        this.suggestions = suggestions;
        this.serviceLevels = serviceLevels;
        this.access = access;
        this.audit = audit;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    @Override
    public GetTicketOutcome get(String number, Actor actor) {
        TicketNumber parsed;
        try {
            parsed = new TicketNumber(number == null ? "" : number.strip());
        } catch (InvalidValue invalid) {
            return new NotFound(number);
        }
        return unitOfWork.inTransaction(() -> {
            var found = tickets.byNumber(parsed).filter(ticket -> access.maySee(actor, ticket));
            if (found.isEmpty()) {
                return new NotFound(number);
            }
            var ticket = found.get();
            if (access.readsOutsideOwnTeams(actor, ticket)) {
                audit.record(actor, "ticket.read-outside-own-teams", ticket.number());
            }
            return new Found(view(ticket, actor));
        });
    }

    private TicketView view(Ticket ticket, Actor actor) {
        var internal = access.seesInternalComments(actor);
        var suggestion = internal ? suggestions.byTicket(ticket.id()) : Optional.<TriageSuggestion>empty();
        var toReview = suggestion.filter(s -> !s.isReviewed()).isPresent();
        var solution = switch (ticket.state()) {
            case Resolved(Instant _, String text) -> Optional.of(text);
            case Closed(Instant _, String text) -> Optional.of(text);
            case New _, Assigned _, WaitingForCustomer _ -> Optional.<String>empty();
        };
        return new TicketView(ticket.id(), ticket.number(), ticket.title().value(), ticket.description().value(),
                ticket.category(), ticket.priority(), TicketStatus.of(ticket.state()), solution,
                ticket.customer(), ticket.reporter(), ticket.team(), ticket.agent(), ticket.createdAt(),
                ticket.comments().stream().filter(comment -> internal || !comment.internal()).toList(),
                ticket.attachments(), serviceLevels.of(ticket.id()), suggestion,
                access.actionsOn(actor, ticket, toReview, clock.instant()), ticket.version());
    }
}
