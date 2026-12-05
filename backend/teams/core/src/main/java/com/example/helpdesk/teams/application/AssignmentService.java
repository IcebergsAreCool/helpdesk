package com.example.helpdesk.teams.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.Channel;
import com.example.helpdesk.kernel.Permission;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.kernel.Values;
import com.example.helpdesk.kernel.Violation;
import com.example.helpdesk.teams.application.ReassignTicket.ReassignOutcome;
import com.example.helpdesk.teams.domain.Assignment;
import com.example.helpdesk.teams.domain.AssignmentOutcome;
import com.example.helpdesk.teams.domain.AssignmentOutcome.AssignedTo;
import com.example.helpdesk.teams.domain.AssignmentOutcome.NoAgentAvailable;
import com.example.helpdesk.teams.domain.RoutingPolicy;
import com.example.helpdesk.teams.domain.TicketAssigned;
import com.example.helpdesk.teams.domain.TicketToRoute;
import java.time.Clock;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public final class AssignmentService implements AssignTicket, ReassignTicket, TrackWorkload {

    private final Teams teams;
    private final Assignments assignments;
    private final TeamEvents events;
    private final TeamId firstLevel;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public AssignmentService(Teams teams, Assignments assignments, TeamEvents events, TeamId firstLevel,
                             UnitOfWork unitOfWork, Clock clock) {
        this.teams = teams;
        this.assignments = assignments;
        this.events = events;
        this.firstLevel = firstLevel;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    @Override
    public AssignmentOutcome assign(TicketToRoute ticket, Instant createdAt, Actor actor) {
        return unitOfWork.inTransaction(() -> {
            var existing = assignments.byTicket(ticket.ticket());
            if (existing.isPresent()) {   // the same event a second time
                return new AssignedTo(existing.get().team(), existing.get().agent());
            }
            var all = teams.all();
            var teamId = RoutingPolicy.forTeams(all, firstLevel).teamFor(ticket);
            var team = all.stream().filter(t -> t.id().equals(teamId)).findFirst();
            if (team.isEmpty()) {
                return new NoAgentAvailable(teamId);
            }
            var outcome = RoutingPolicy.agentIn(team.get(), assignments.openTicketsPerAgent());
            if (outcome instanceof AssignedTo(TeamId chosenTeam, AgentId agent)) {
                assignments.save(new Assignment(ticket.ticket(), ticket.customer(), ticket.category(),
                        chosenTeam, agent, true));
                events.publish(List.of(new TicketAssigned(ticket.ticket(), chosenTeam, agent, clock.instant())));
            }
            return outcome;
        });
    }

    @Override
    public ReassignOutcome reassign(TicketId ticket, String team, String agent, Actor actor) {
        if (actor.channel() != Channel.EVENT && !actor.may(Permission.REASSIGN_TICKETS)) {
            return new ReassignOutcome.NotAllowed("Only a team lead may move tickets to another team.");
        }
        var violations = new ArrayList<Violation>();
        var teamId = Values.parse("team", team, TeamId::new, violations);
        var agentId = agent == null || agent.isBlank() ? Optional.<AgentId>empty()
                : Values.parse("agent", agent, AgentId::new, violations);
        return unitOfWork.inTransaction(() -> {
            var existing = assignments.byTicket(ticket);
            if (existing.isEmpty()) {
                return new ReassignOutcome.NotFound(ticket);
            }
            var target = teamId.flatMap(teams::byId);
            if (teamId.isPresent() && target.isEmpty()) {
                violations.add(new Violation("team", "team.unknown", "There is no team " + team + "."));
            }
            if (target.isPresent() && agentId.isPresent() && !target.get().members().contains(agentId.get())) {
                violations.add(new Violation("agent", "agent.not-in-team",
                        "The agent " + agent + " is not a member of team " + team + "."));
            }
            if (!violations.isEmpty()) {
                return new ReassignOutcome.Rejected(List.copyOf(violations));
            }
            var outcome = agentId.<AssignmentOutcome>map(chosen -> new AssignedTo(target.get().id(), chosen))
                    .orElseGet(() -> RoutingPolicy.agentIn(target.get(), assignments.openTicketsPerAgent()));
            return switch (outcome) {
                case AssignedTo(TeamId newTeam, AgentId newAgent) -> {
                    assignments.save(existing.get().to(newTeam, newAgent));
                    events.publish(List.of(new TicketAssigned(ticket, newTeam, newAgent, clock.instant())));
                    yield new ReassignOutcome.Reassigned(newTeam, newAgent);
                }
                case NoAgentAvailable(TeamId empty) -> new ReassignOutcome.Rejected(List.of(new Violation("team",
                        "team.empty", "Team " + empty + " has no members.")));
            };
        });
    }

    @Override
    public void ticketDone(TicketId ticket, Actor actor) {
        unitOfWork.inTransaction(() -> {
            assignments.byTicket(ticket).filter(Assignment::open).ifPresent(a -> assignments.save(a.closed()));
            return null;
        });
    }

    @Override
    public void ticketReopened(TicketId ticket, Actor actor) {
        unitOfWork.inTransaction(() -> {
            assignments.byTicket(ticket).filter(a -> !a.open()).ifPresent(a -> assignments.save(a.reopened()));
            return null;
        });
    }
}
