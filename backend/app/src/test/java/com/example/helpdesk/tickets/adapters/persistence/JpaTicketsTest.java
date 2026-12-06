package com.example.helpdesk.tickets.adapters.persistence;

import com.example.helpdesk.tickets.application.Tickets;
import com.example.helpdesk.tickets.application.TicketsContract;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.function.Supplier;

/** The same expectations as for the fake in the core, against PostgreSQL (Chapter 20). */
@QuarkusTest
class JpaTicketsTest extends TicketsContract {

    @Inject
    Tickets tickets;

    @Override
    protected Tickets tickets() {
        return tickets;
    }

    @Override
    protected <T> T inTransaction(Supplier<T> work) {
        return QuarkusTransaction.requiringNew().call(work::get);
    }
}
