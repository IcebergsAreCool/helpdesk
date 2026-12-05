package com.example.helpdesk.teams.domain;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import java.time.Instant;

public record TicketAssigned(TicketId ticket, TeamId team, AgentId agent, Instant assignedAt) implements TeamEvent {
}
