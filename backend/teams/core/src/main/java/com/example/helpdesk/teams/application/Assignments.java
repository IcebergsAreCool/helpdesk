package com.example.helpdesk.teams.application;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.teams.domain.Assignment;
import java.util.Map;
import java.util.Optional;

public interface Assignments {
    Optional<Assignment> byTicket(TicketId ticket);
    void save(Assignment assignment);
    /** The number of open tickets of each agent who has any. */
    Map<AgentId, Long> openTicketsPerAgent();
}
