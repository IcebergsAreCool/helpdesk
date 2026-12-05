package com.example.helpdesk.teams.application;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.teams.domain.Assignment;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public final class InMemoryAssignments implements Assignments {

    private final Map<TicketId, Assignment> assignments = new HashMap<>();

    @Override
    public Optional<Assignment> byTicket(TicketId ticket) {
        return Optional.ofNullable(assignments.get(ticket));
    }

    @Override
    public void save(Assignment assignment) {
        assignments.put(assignment.ticket(), assignment);
    }

    @Override
    public Map<AgentId, Long> openTicketsPerAgent() {
        return assignments.values().stream().filter(Assignment::open)
                .collect(Collectors.groupingBy(Assignment::agent, Collectors.counting()));
    }
}
