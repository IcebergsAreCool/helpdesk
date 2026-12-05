package com.example.helpdesk.teams.domain;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import java.time.Instant;

/** A deadline at risk or missed, for the overview of the team lead. */
public record Escalation(TicketId ticket, TeamId team, AgentId agent, String deadline, boolean missed, Instant at) {
}
