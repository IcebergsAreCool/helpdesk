package com.example.helpdesk.teams.application;

import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.teams.domain.Team;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public final class InMemoryTeams implements Teams {

    private final Map<TeamId, Team> teams = new LinkedHashMap<>();

    @Override
    public List<Team> all() {
        return List.copyOf(teams.values());
    }

    @Override
    public Optional<Team> byId(TeamId id) {
        return Optional.ofNullable(teams.get(id));
    }

    @Override
    public void save(Team team) {
        teams.put(team.id(), team);
    }
}
