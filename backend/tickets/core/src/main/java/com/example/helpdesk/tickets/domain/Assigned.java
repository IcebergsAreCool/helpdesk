package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.TeamId;
import java.util.Objects;

public record Assigned(TeamId team, AgentId agent) implements TicketState {

    public Assigned {
        Objects.requireNonNull(team, "team");
        Objects.requireNonNull(agent, "agent");
    }
}
