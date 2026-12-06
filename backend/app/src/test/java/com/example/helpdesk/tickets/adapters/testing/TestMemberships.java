package com.example.helpdesk.tickets.adapters.testing;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.UserId;
import com.example.helpdesk.tickets.application.RecordTeamMembership;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Instant;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * Adds users to the Tickets module's copy of the teams, as the
 * TeamMembershipChanged events from the Teams module would.
 */
@ApplicationScoped
public class TestMemberships {

    private final RecordTeamMembership recordTeamMembership;
    private final Map<String, Set<UserId>> members = new HashMap<>();

    TestMemberships(RecordTeamMembership recordTeamMembership) {
        this.recordTeamMembership = recordTeamMembership;
    }

    public synchronized void add(String user, String team) {
        var teamMembers = members.computeIfAbsent(team, _ -> new HashSet<>());
        teamMembers.add(new UserId(user));
        recordTeamMembership.record(new TeamId(team), Set.copyOf(teamMembers), Set.of(), Instant.now(),
                Actor.forEvent("teams"));
    }
}
