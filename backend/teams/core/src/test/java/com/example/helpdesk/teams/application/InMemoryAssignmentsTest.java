package com.example.helpdesk.teams.application;

import java.util.function.Supplier;

class InMemoryAssignmentsTest extends AssignmentsContract {

    private final InMemoryAssignments assignments = new InMemoryAssignments();

    @Override
    protected Assignments assignments() {
        return assignments;
    }

    @Override
    protected <T> T inTransaction(Supplier<T> work) {
        return work.get();
    }
}
