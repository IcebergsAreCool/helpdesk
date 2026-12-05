package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.Page;
import com.example.helpdesk.kernel.PageRequest;
import com.example.helpdesk.kernel.Permission;
import com.example.helpdesk.kernel.UnitOfWork;

public final class FindTicketsService implements FindTickets {

    private final TicketQueries queries;
    private final UnitOfWork unitOfWork;

    public FindTicketsService(TicketQueries queries, UnitOfWork unitOfWork) {
        this.queries = queries;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public Page<TicketSummary> find(TicketFilter filter, PageRequest page, Actor actor) {
        if (!actor.may(Permission.READ_TICKETS)) {
            return Page.empty();
        }
        return unitOfWork.inTransaction(() -> queries.find(filter, Visibility.of(actor), page));
    }
}
