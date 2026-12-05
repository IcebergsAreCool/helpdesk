package com.example.helpdesk.teams.domain;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;

/** Who works on a ticket, and whether it is still open: the basis of every agent's workload. */
public record Assignment(TicketId ticket, CustomerId customer, String category, TeamId team, AgentId agent,
                         boolean open) {

    public Assignment to(TeamId newTeam, AgentId newAgent) {
        return new Assignment(ticket, customer, category, newTeam, newAgent, open);
    }

    public Assignment closed() {
        return new Assignment(ticket, customer, category, team, agent, false);
    }

    public Assignment reopened() {
        return new Assignment(ticket, customer, category, team, agent, true);
    }
}
