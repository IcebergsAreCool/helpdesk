package com.example.helpdesk.teams.adapters.persistence;

import com.example.helpdesk.teams.application.Teams;
import com.example.helpdesk.teams.application.TeamsContract;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.function.Supplier;

/** The same expectations as for the fake in the core, against PostgreSQL (Chapter 20). */
@QuarkusTest
class JpaTeamsTest extends TeamsContract {

    @Inject
    Teams teams;

    @Override
    protected Teams teams() {
        return teams;
    }

    @Override
    protected <T> T inTransaction(Supplier<T> work) {
        return QuarkusTransaction.requiringNew().call(work::get);
    }
}
