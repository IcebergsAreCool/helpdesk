package com.example.helpdesk.teams.domain;

import com.example.helpdesk.kernel.TeamId;
import java.util.Optional;

/** One rule of routing: it names a team for a ticket, or has no answer. */
@FunctionalInterface
public interface RoutingRule {
    Optional<TeamId> teamFor(TicketToRoute ticket);
}
