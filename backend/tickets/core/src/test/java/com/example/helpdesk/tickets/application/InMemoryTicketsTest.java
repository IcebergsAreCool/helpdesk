package com.example.helpdesk.tickets.application;

import java.util.function.Supplier;

class InMemoryTicketsTest extends TicketsContract {
    private final InMemoryTickets tickets = new InMemoryTickets();
    @Override protected Tickets tickets() { return tickets; }
    @Override protected <T> T inTransaction(Supplier<T> work) { return work.get(); }
}
