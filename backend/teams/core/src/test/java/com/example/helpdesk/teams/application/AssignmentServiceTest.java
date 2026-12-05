package com.example.helpdesk.teams.application;

import static com.example.helpdesk.kernel.ActorBuilder.aTeamLead;
import static com.example.helpdesk.kernel.ActorBuilder.anAgent;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.DirectUnitOfWork;
import com.example.helpdesk.kernel.MutableClock;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.teams.application.ReassignTicket.ReassignOutcome;
import com.example.helpdesk.teams.domain.AssignmentOutcome.AssignedTo;
import com.example.helpdesk.teams.domain.Skill;
import com.example.helpdesk.teams.domain.Team;
import com.example.helpdesk.teams.domain.TicketAssigned;
import com.example.helpdesk.teams.domain.TicketToRoute;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class AssignmentServiceTest {

    private final MutableClock clock = MutableClock.at("2026-11-02T09:00:00Z");
    private final InMemoryTeams teams = new InMemoryTeams();
    private final InMemoryAssignments assignments = new InMemoryAssignments();
    private final RecordingTeamEvents events = new RecordingTeamEvents();
    private final AssignmentService service = new AssignmentService(teams, assignments, events,
            new TeamId("first-level"), new DirectUnitOfWork(), clock);
    private final Actor tickets = Actor.forEvent("tickets");

    @BeforeEach
    void teams() {
        teams.save(new Team(new TeamId("first-level"), "First level", Set.of(), Set.of(new AgentId("agent-0001")), Set.of()));
        teams.save(new Team(new TeamId("network"), "Network", Set.of(new Skill("network")),
                Set.of(new AgentId("agent-0815"), new AgentId("agent-0816")), Set.of()));
    }

    private TicketToRoute ticket(String category) {
        return new TicketToRoute(new TicketId(UUID.randomUUID()), new CustomerId("acme"), category);
    }

    @Test
    void new_tickets_are_spread_over_the_team() {
        var first = service.assign(ticket("NETWORK"), clock.instant(), tickets);
        var second = service.assign(ticket("NETWORK"), clock.instant(), tickets);

        assertThat(first).isEqualTo(new AssignedTo(new TeamId("network"), new AgentId("agent-0815")));
        assertThat(second).isEqualTo(new AssignedTo(new TeamId("network"), new AgentId("agent-0816")));
        assertThat(events.published()).hasSize(2).allMatch(TicketAssigned.class::isInstance);
    }

    @Test
    void the_same_event_twice_assigns_once() {
        var ticket = ticket("NETWORK");

        service.assign(ticket, clock.instant(), tickets);
        service.assign(ticket, clock.instant(), tickets);

        assertThat(events.published()).hasSize(1);
    }

    @Test
    void a_team_lead_moves_a_ticket_and_an_agent_may_not() {
        var ticket = ticket("NETWORK");
        service.assign(ticket, clock.instant(), tickets);

        var byAgent = service.reassign(ticket.ticket(), "first-level", null, anAgent("agent-0815").build());
        var byLead = service.reassign(ticket.ticket(), "first-level", null, aTeamLead("lead-1").build());

        assertThat(byAgent).isInstanceOf(ReassignOutcome.NotAllowed.class);
        assertThat(byLead).isEqualTo(new ReassignOutcome.Reassigned(new TeamId("first-level"), new AgentId("agent-0001")));
    }

    @Test
    void a_resolved_ticket_no_longer_counts_for_the_workload() {
        var ticket = ticket("NETWORK");
        service.assign(ticket, clock.instant(), tickets);

        service.ticketDone(ticket.ticket(), tickets);

        assertThat(assignments.openTicketsPerAgent()).isEmpty();
    }
}
