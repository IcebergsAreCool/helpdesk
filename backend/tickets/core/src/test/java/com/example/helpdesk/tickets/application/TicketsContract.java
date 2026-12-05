package com.example.helpdesk.tickets.application;

import static com.example.helpdesk.tickets.domain.TicketBuilder.aTicket;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.ConcurrentChange;
import com.example.helpdesk.kernel.UserId;
import com.example.helpdesk.tickets.domain.AuthorKind;
import com.example.helpdesk.tickets.domain.Comment;
import com.example.helpdesk.tickets.domain.CommentText;
import java.time.Instant;
import java.util.function.Supplier;
import org.junit.jupiter.api.Test;

/**
 * What every implementation of {@link Tickets} must do. Runs against the fake
 * and against the real adapter, so that both behave the same.
 */
public abstract class TicketsContract {

    protected static final Instant NOW = Instant.parse("2026-11-02T10:00:00Z");
    protected static final AgentId AGENT = new AgentId("agent-0815");

    protected abstract Tickets tickets();

    protected abstract <T> T inTransaction(Supplier<T> work);

    @Test
    void a_ticket_is_loaded_exactly_as_it_was_saved() {
        var ticket = aTicket().assignedTo("network", "agent-0815").withAttachments(2).build();
        inTransaction(() -> { tickets().add(ticket); return null; });

        var loaded = inTransaction(() -> tickets().byNumber(ticket.number()).orElseThrow());

        assertThat(loaded.snapshot()).isEqualTo(ticket.snapshot());
    }

    @Test
    void every_state_is_stored_and_loaded() {
        for (var ticket : java.util.List.of(aTicket().build(),
                aTicket().assignedTo("network", "agent-0815").build(),
                aTicket().waitingForCustomerSince(NOW).build(),
                aTicket().resolvedAt(NOW).build(),
                aTicket().closedAt(NOW).build())) {
            inTransaction(() -> { tickets().add(ticket); return null; });

            var loaded = inTransaction(() -> tickets().byId(ticket.id()).orElseThrow());

            assertThat(loaded.snapshot()).isEqualTo(ticket.snapshot());
        }
    }

    @Test
    void a_change_is_saved_with_a_new_version() {
        var ticket = aTicket().assignedTo("network", "agent-0815").build();
        inTransaction(() -> { tickets().add(ticket); return null; });
        var loaded = inTransaction(() -> tickets().byNumber(ticket.number()).orElseThrow());

        loaded.addComment(new Comment(new UserId("agent-0815"), AuthorKind.AGENT, new CommentText("On it."), NOW, false));
        var version = inTransaction(() -> tickets().update(loaded));

        var reloaded = inTransaction(() -> tickets().byNumber(ticket.number()).orElseThrow());
        assertThat(version).isEqualTo(loaded.version() + 1);
        assertThat(reloaded.version()).isEqualTo(version);
        assertThat(reloaded.comments()).hasSize(1);
    }

    @Test
    void a_change_based_on_an_outdated_version_is_rejected() {
        var ticket = aTicket().assignedTo("network", "agent-0815").build();
        inTransaction(() -> { tickets().add(ticket); return null; });
        var first = inTransaction(() -> tickets().byNumber(ticket.number()).orElseThrow());
        var second = inTransaction(() -> tickets().byNumber(ticket.number()).orElseThrow());

        first.waitForCustomer(NOW);
        inTransaction(() -> tickets().update(first));
        second.resolve("Restarted the router.", AGENT, NOW);

        assertThatThrownBy(() -> inTransaction(() -> tickets().update(second)))
                .isInstanceOf(ConcurrentChange.class);
    }

    @Test
    void numbers_are_never_handed_out_twice() {
        var first = inTransaction(() -> tickets().nextNumber());
        var second = inTransaction(() -> tickets().nextNumber());

        assertThat(first).isNotEqualTo(second);
    }
}
