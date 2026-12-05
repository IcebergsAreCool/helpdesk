package com.example.helpdesk.teams.domain;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.teams.domain.AssignmentOutcome.AssignedTo;
import com.example.helpdesk.teams.domain.AssignmentOutcome.NoAgentAvailable;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Chooses a team with a list of rules, where the first rule that names a team
 * wins, and within the team the agent with the fewest open tickets.
 */
public final class RoutingPolicy {

    private final List<RoutingRule> rules;

    public RoutingPolicy(List<RoutingRule> rules) {
        this.rules = List.copyOf(rules);
    }

    /** The helpdesk's rules: a team that serves the customer and has the skill, else the first-level team. */
    public static RoutingPolicy forTeams(Collection<Team> teams, TeamId firstLevel) {
        return new RoutingPolicy(List.of(
                ticket -> teams.stream()
                        .filter(team -> team.serves(ticket.customer()))
                        .filter(team -> team.has(Skill.forCategory(ticket.category())))
                        .min(Comparator.comparing(team -> team.id().value()))
                        .map(Team::id),
                ticket -> Optional.of(firstLevel)));
    }

    public TeamId teamFor(TicketToRoute ticket) {
        return rules.stream()
                .map(rule -> rule.teamFor(ticket))
                .flatMap(Optional::stream)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("The last routing rule always has an answer"));
    }

    /** The agent of the team with the fewest open tickets; on a tie, the one first in alphabetical order. */
    public static AssignmentOutcome agentIn(Team team, Map<AgentId, Long> openTickets) {
        return team.members().stream()
                .min(Comparator.<AgentId>comparingLong(agent -> openTickets.getOrDefault(agent, 0L))
                        .thenComparing(AgentId::value))
                .<AssignmentOutcome>map(agent -> new AssignedTo(team.id(), agent))
                .orElseGet(() -> new NoAgentAvailable(team.id()));
    }
}
