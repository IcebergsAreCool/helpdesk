package com.example.helpdesk.teams.adapters.rest;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.teams.domain.Skill;
import com.example.helpdesk.teams.domain.Team;
import java.util.List;

/** A team. {@code customers} is empty if the team serves all customers. */
public record TeamDetails(String id, String name, List<String> skills, List<String> members, List<String> customers) {

    static TeamDetails from(Team team) {
        return new TeamDetails(team.id().value(), team.name(),
                team.skills().stream().map(Skill::name).sorted().toList(),
                team.members().stream().map(AgentId::value).sorted().toList(),
                team.customers().stream().map(CustomerId::value).sorted().toList());
    }
}
