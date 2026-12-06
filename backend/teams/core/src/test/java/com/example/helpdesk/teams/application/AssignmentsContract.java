package com.example.helpdesk.teams.application;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.teams.domain.Assignment;
import java.util.UUID;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/** What every implementation of {@link Assignments} must do, against the fake and the real adapter. */
public abstract class AssignmentsContract {

    protected abstract Assignments assignments();

    protected abstract <T> T inTransaction(Supplier<T> work);

    /** An agent of its own for each test, so that the counts of a shared database stay apart. */
    private final AgentId agent = new AgentId("agent-" + UUID.randomUUID().toString().substring(0, 8));

    private Assignment anAssignment() {
        return new Assignment(new TicketId(UUID.randomUUID()), new CustomerId("acme"), "NETWORK",
                new TeamId("network"), agent, true);
    }

    @Test
    void a_new_assignment_is_loaded_exactly_as_it_was_saved() {
        var assignment = anAssignment();
        inTransaction(() -> { assignments().save(assignment); return null; });

        assertThat(inTransaction(() -> assignments().byTicket(assignment.ticket()))).contains(assignment);
    }

    @Test
    void moving_a_ticket_replaces_its_assignment() {
        var assignment = anAssignment();
        inTransaction(() -> { assignments().save(assignment); return null; });
        var moved = assignment.to(new TeamId("workplace"), new AgentId("lead-network"));
        inTransaction(() -> { assignments().save(moved); return null; });

        assertThat(inTransaction(() -> assignments().byTicket(assignment.ticket()))).contains(moved);
    }

    @Test
    void only_open_tickets_count_for_an_agent() {
        var open = anAssignment();
        var done = anAssignment().closed();
        inTransaction(() -> { assignments().save(open); assignments().save(done); return null; });

        assertThat(inTransaction(() -> assignments().openTicketsPerAgent())).containsEntry(agent, 1L);
    }
}
