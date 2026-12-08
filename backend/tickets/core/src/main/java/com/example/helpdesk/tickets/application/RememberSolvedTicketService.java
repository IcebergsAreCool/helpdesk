package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.tickets.application.SimilarTickets.SolvedTicket;
import com.example.helpdesk.tickets.domain.Assigned;
import com.example.helpdesk.tickets.domain.Closed;
import com.example.helpdesk.tickets.domain.New;
import com.example.helpdesk.tickets.domain.Resolved;
import com.example.helpdesk.tickets.domain.Ticket;
import com.example.helpdesk.tickets.domain.WaitingForCustomer;
import java.time.Instant;
import java.util.Optional;

/**
 * Stores the embedding of a solved ticket, resolved or already closed. The
 * model is called after the transaction, never inside it.
 */
public final class RememberSolvedTicketService implements RememberSolvedTicket {

    private final Tickets tickets;
    private final SimilarTickets similarTickets;
    private final UnitOfWork unitOfWork;

    public RememberSolvedTicketService(Tickets tickets, SimilarTickets similarTickets, UnitOfWork unitOfWork) {
        this.tickets = tickets;
        this.similarTickets = similarTickets;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public boolean remember(TicketId id) {
        var solved = unitOfWork.inTransaction(() -> tickets.byId(id)
                .flatMap(ticket -> solution(ticket)
                        .map(solution -> new SolvedTicket(ticket.id(), ticket.title(), ticket.description(), solution))));
        // outside the transaction: the adapter calls the embedding model. A ticket that is not solved has nothing
        // to remember.
        return solved.map(similarTickets::remember).orElse(true);
    }

    private static Optional<String> solution(Ticket ticket) {
        return switch (ticket.state()) {
            case Resolved(Instant _, String solution) -> Optional.of(solution);
            case Closed(Instant _, String solution) -> Optional.of(solution);
            case New _, Assigned _, WaitingForCustomer _ -> Optional.empty();
        };
    }
}
