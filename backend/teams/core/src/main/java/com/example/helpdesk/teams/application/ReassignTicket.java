package com.example.helpdesk.teams.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.Violation;
import java.util.List;

/**
 * Moves a ticket to another team, and optionally to a chosen agent. A team
 * lead does it in the web app; an agent's accepted suggestion does it through
 * TicketReclassified.
 */
public interface ReassignTicket {

    ReassignOutcome reassign(TicketId ticket, String team, String agent, Actor actor);

    sealed interface ReassignOutcome {
        record Reassigned(TeamId team, AgentId agent) implements ReassignOutcome {}
        record NotFound(TicketId ticket) implements ReassignOutcome {}
        record NotAllowed(String reason) implements ReassignOutcome {}
        record Rejected(List<Violation> violations) implements ReassignOutcome {}
    }
}
