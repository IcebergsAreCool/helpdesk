package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;

/** Records the team and agent that the Teams module chose. Started by the TicketAssigned event. */
public interface RecordAssignment {
    void record(TicketId ticket, TeamId team, AgentId agent, Actor actor);
}
