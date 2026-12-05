package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.UserId;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

public final class InMemoryTeamMemberships implements TeamMemberships {

    private record Copy(Set<UserId> members, Set<CustomerId> customers, Instant changedAt) {}

    private final Map<TeamId, Copy> teams = new HashMap<>();

    /** A team that serves all customers. */
    public InMemoryTeamMemberships team(String team, String... members) {
        record(new TeamId(team), Set.of(members).stream().map(UserId::new).collect(Collectors.toSet()),
                Set.of(), Instant.EPOCH);
        return this;
    }

    @Override
    public Set<TeamId> teamsOf(UserId user) {
        return teams.entrySet().stream()
                .filter(entry -> entry.getValue().members().contains(user))
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    @Override
    public Set<TeamId> teamsServing(CustomerId customer) {
        return teams.entrySet().stream()
                .filter(entry -> entry.getValue().customers().isEmpty()
                        || entry.getValue().customers().contains(customer))
                .map(Map.Entry::getKey)
                .collect(Collectors.toSet());
    }

    @Override
    public void record(TeamId team, Set<UserId> members, Set<CustomerId> customers, Instant changedAt) {
        var current = teams.get(team);
        if (current == null || changedAt.isAfter(current.changedAt())) {
            teams.put(team, new Copy(Set.copyOf(members), Set.copyOf(customers), changedAt));
        }
    }
}
