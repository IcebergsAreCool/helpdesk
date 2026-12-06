package com.example.helpdesk.teams.adapters.rest;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.Channel;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.platform.security.TokenActors;
import com.example.helpdesk.teams.application.Teams;
import com.example.helpdesk.teams.domain.Team;
import jakarta.enterprise.context.RequestScoped;
import java.util.stream.Collectors;

/** The Teams module owns the memberships, so it reads the user's teams from its own data. */
@RequestScoped
public class TeamActors {

    private final TokenActors tokens;
    private final Teams teams;

    TeamActors(TokenActors tokens, Teams teams) {
        this.tokens = tokens;
        this.teams = teams;
    }

    public Actor current(Channel channel) {
        var agent = new AgentId(tokens.user().value());
        var own = teams.all().stream()
                .filter(team -> team.members().contains(agent))
                .map(Team::id)
                .collect(Collectors.<TeamId>toSet());
        return tokens.current(channel, own);
    }
}
