package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.tickets.domain.TicketStatus;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** The conditions of a list of tickets. Empty states mean all states. */
public record TicketFilter(Set<TicketStatus> states, Optional<TeamId> team) {

    public TicketFilter {
        states = Set.copyOf(states);
        Objects.requireNonNull(team, "team");
    }

    public static TicketFilter all() {
        return new TicketFilter(Set.of(), Optional.empty());
    }

    public Set<String> stateNames() {
        return states.stream().map(Enum::name).collect(Collectors.toSet());
    }
}
