package com.example.helpdesk.tickets.application;

import java.util.function.Supplier;

class InMemoryTicketQueriesTest extends TicketQueriesContract {
    private final InMemoryTickets tickets = new InMemoryTickets();
    private final InMemoryTicketQueries queries = new InMemoryTicketQueries(tickets);
    @Override protected Tickets tickets() { return tickets; }
    @Override protected TicketQueries queries() { return queries; }
    @Override protected <T> T inTransaction(Supplier<T> work) { return work.get(); }
}
