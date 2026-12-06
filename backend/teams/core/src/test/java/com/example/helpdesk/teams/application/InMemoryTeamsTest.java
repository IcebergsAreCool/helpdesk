package com.example.helpdesk.teams.application;

import java.util.function.Supplier;

class InMemoryTeamsTest extends TeamsContract {

    private final InMemoryTeams teams = new InMemoryTeams();

    @Override
    protected Teams teams() {
        return teams;
    }

    @Override
    protected <T> T inTransaction(Supplier<T> work) {
        return work.get();
    }
}
