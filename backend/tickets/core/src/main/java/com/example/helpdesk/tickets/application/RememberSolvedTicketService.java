package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.tickets.application.SimilarTickets.SolvedTicket;
import com.example.helpdesk.tickets.domain.Resolved;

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
    public void remember(TicketId id) {
        var solved = unitOfWork.inTransaction(() -> tickets.byId(id)
                .filter(ticket -> ticket.state() instanceof Resolved)
                .map(ticket -> new SolvedTicket(ticket.id(), ticket.title(), ticket.description(),
                        ((Resolved) ticket.state()).solution())));
        // outside the transaction: the adapter calls the embedding model
        solved.ifPresent(similarTickets::remember);
    }
}
