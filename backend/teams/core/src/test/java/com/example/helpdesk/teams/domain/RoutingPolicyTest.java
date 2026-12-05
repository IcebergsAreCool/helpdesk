package com.example.helpdesk.teams.domain;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.teams.domain.AssignmentOutcome.AssignedTo;
import com.example.helpdesk.teams.domain.AssignmentOutcome.NoAgentAvailable;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class RoutingPolicyTest {

    private static final TeamId FIRST_LEVEL = new TeamId("first-level");
    private final Team network = new Team(new TeamId("network"), "Network", Set.of(new Skill("network")),
            Set.of(new AgentId("agent-0815"), new AgentId("agent-0816")), Set.of());
    private final Team initechOnly = new Team(new TeamId("initech-desk"), "Initech desk", Set.of(new Skill("hardware")),
            Set.of(new AgentId("agent-0900")), Set.of(new CustomerId("initech")));

    private static TicketToRoute ticket(String customer, String category) {
        return new TicketToRoute(new TicketId(UUID.randomUUID()), new CustomerId(customer), category);
    }

    @Test
    void a_team_with_the_skill_gets_the_ticket() {
        var policy = RoutingPolicy.forTeams(List.of(network, initechOnly), FIRST_LEVEL);

        assertThat(policy.teamFor(ticket("acme", "NETWORK"))).isEqualTo(network.id());
    }

    @Test
    void a_team_that_does_not_serve_the_customer_does_not_get_the_ticket() {
        var policy = RoutingPolicy.forTeams(List.of(network, initechOnly), FIRST_LEVEL);

        assertThat(policy.teamFor(ticket("acme", "HARDWARE"))).isEqualTo(FIRST_LEVEL);
        assertThat(policy.teamFor(ticket("initech", "HARDWARE"))).isEqualTo(initechOnly.id());
    }

    @Test
    void the_agent_with_the_fewest_open_tickets_gets_the_ticket() {
        var outcome = RoutingPolicy.agentIn(network, Map.of(new AgentId("agent-0815"), 3L, new AgentId("agent-0816"), 1L));

        assertThat(outcome).isEqualTo(new AssignedTo(network.id(), new AgentId("agent-0816")));
    }

    @Test
    void a_team_without_members_has_no_agent() {
        var empty = new Team(new TeamId("empty"), "Empty", Set.of(), Set.of(), Set.of());

        assertThat(RoutingPolicy.agentIn(empty, Map.of())).isEqualTo(new NoAgentAvailable(empty.id()));
    }
}
