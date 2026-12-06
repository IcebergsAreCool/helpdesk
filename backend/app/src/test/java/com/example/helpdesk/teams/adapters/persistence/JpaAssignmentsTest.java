package com.example.helpdesk.teams.adapters.persistence;

import com.example.helpdesk.teams.application.Assignments;
import com.example.helpdesk.teams.application.AssignmentsContract;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.function.Supplier;

/** The same expectations as for the fake in the core, against PostgreSQL (Chapter 20). */
@QuarkusTest
class JpaAssignmentsTest extends AssignmentsContract {

    @Inject
    Assignments assignments;

    @Override
    protected Assignments assignments() {
        return assignments;
    }

    @Override
    protected <T> T inTransaction(Supplier<T> work) {
        return QuarkusTransaction.requiringNew().call(work::get);
    }
}
