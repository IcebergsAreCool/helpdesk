package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.tickets.application.FindSimilarTicketsOutcome.Found;
import com.example.helpdesk.tickets.application.FindSimilarTicketsOutcome.NotAllowed;
import com.example.helpdesk.tickets.application.FindSimilarTicketsOutcome.NotFound;
import com.example.helpdesk.tickets.application.Visibility.AllOrganizations;
import com.example.helpdesk.tickets.application.Visibility.OneOrganization;
import com.example.helpdesk.tickets.domain.TicketNumber;

/**
 * Similar tickets come from all organizations, so only staff may see them: an
 * actor whose visibility is limited to one organization is refused.
 */
public final class FindSimilarTicketsService implements FindSimilarTickets {

    static final int LIMIT = 5;

    private final Tickets tickets;
    private final SimilarTickets similarTickets;
    private final TicketAccess access;
    private final UnitOfWork unitOfWork;

    public FindSimilarTicketsService(Tickets tickets, SimilarTickets similarTickets, TicketAccess access,
                                     UnitOfWork unitOfWork) {
        this.tickets = tickets;
        this.similarTickets = similarTickets;
        this.access = access;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public FindSimilarTicketsOutcome find(TicketNumber number, Actor actor) {
        switch (Visibility.of(actor)) {
            case OneOrganization _ -> {
                return new NotAllowed("Similar tickets are only shown to the helpdesk's staff.");
            }
            case AllOrganizations _ -> { }
        }
        var found = unitOfWork.inTransaction(() -> tickets.byNumber(number)
                .filter(ticket -> access.maySee(actor, ticket)));
        if (found.isEmpty()) {
            return new NotFound(number);
        }
        var ticket = found.get();
        var similar = similarTickets.similarTo(ticket.title(), ticket.description(), LIMIT + 1).stream()
                .filter(other -> !other.number().equals(number))
                .limit(LIMIT)
                .toList();
        return new Found(similar);
    }
}
