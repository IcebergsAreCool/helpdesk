package com.example.helpdesk.tickets.adapters.persistence;

import com.example.helpdesk.tickets.application.TicketQueries;
import com.example.helpdesk.tickets.application.TicketQueriesContract;
import com.example.helpdesk.tickets.application.Tickets;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.function.Supplier;

@QuarkusTest
class JpaTicketQueriesTest extends TicketQueriesContract {

    @Inject
    Tickets tickets;

    @Inject
    TicketQueries queries;

    @Override
    protected Tickets tickets() {
        return tickets;
    }

    @Override
    protected TicketQueries queries() {
        return queries;
    }

    @Override
    protected <T> T inTransaction(Supplier<T> work) {
        return QuarkusTransaction.requiringNew().call(work::get);
    }
}
