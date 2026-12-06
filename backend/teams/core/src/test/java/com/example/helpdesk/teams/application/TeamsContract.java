package com.example.helpdesk.teams.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.teams.domain.Skill;
import com.example.helpdesk.teams.domain.Team;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/**
 * What every implementation of {@link Teams} must do. Runs against the fake
 * and against the real adapter, so that both behave the same.
 */
public abstract class TeamsContract {

    protected abstract Teams teams();

    protected abstract <T> T inTransaction(Supplier<T> work);

    /** A team with an ID of its own, so that tests against a shared database do not meet. */
    protected static Team aTeam(String name, Set<String> members) {
        return new Team(new TeamId("team-" + UUID.randomUUID().toString().substring(0, 8)), name,
                Set.of(new Skill("network"), new Skill("outage")),
                members.stream().map(AgentId::new).collect(java.util.stream.Collectors.toSet()),
                Set.of(new CustomerId("acme")));
    }

    @Test
    void a_new_team_is_loaded_exactly_as_it_was_saved() {
        var team = aTeam("Network", Set.of("agent-0815", "lead-network"));
        inTransaction(() -> { teams().save(team); return null; });

        assertThat(inTransaction(() -> teams().byId(team.id()))).contains(team);
    }

    @Test
    void saving_a_team_again_replaces_it() {
        var team = aTeam("Network", Set.of("agent-0815"));
        inTransaction(() -> { teams().save(team); return null; });
        var changed = new Team(team.id(), "Network and outages", Set.of(new Skill("outage")),
                Set.of(new AgentId("lead-network")), Set.of());
        inTransaction(() -> { teams().save(changed); return null; });

        assertThat(inTransaction(() -> teams().byId(team.id()))).contains(changed);
    }

    @Test
    void every_saved_team_is_listed() {
        var first = aTeam("First", Set.of("agent-0815"));
        var second = aTeam("Second", Set.of());
        inTransaction(() -> { teams().save(first); teams().save(second); return null; });

        assertThat(inTransaction(() -> teams().all())).contains(first, second);
    }

    @Test
    void an_unknown_team_is_not_found() {
        assertThat(inTransaction(() -> teams().byId(new TeamId("no-such-team")))).isEmpty();
    }
}
