package com.example.helpdesk.tickets.domain;

import static com.example.helpdesk.tickets.domain.TicketBuilder.aTicket;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.InvalidValue;
import com.example.helpdesk.kernel.MutableClock;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UserId;
import java.time.Duration;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

class TicketTest {

    private static final AgentId AGENT = new AgentId("agent-0815");
    private final MutableClock clock = MutableClock.at("2026-11-02T09:00:00Z");

    private Comment byAgent(String text, boolean internal) {
        return new Comment(new UserId("agent-0815"), AuthorKind.AGENT, new CommentText(text), clock.instant(), internal);
    }

    private Comment byCustomer(String text) {
        return new Comment(new UserId("contact-1"), AuthorKind.CUSTOMER, new CommentText(text), clock.instant(), false);
    }

    @Test
    void opening_a_ticket_records_that_it_was_created() {
        var id = new TicketId(UUID.randomUUID());
        var ticket = Ticket.open(id, new TicketNumber("HD-004711"),
                new NewTicket(new CustomerId("acme"), new UserId("contact-1"), new TicketTitle("VPN is down"),
                        new Description("Nobody can connect."), Category.NETWORK, Priority.HIGH),
                clock.instant());

        assertThat(ticket.state()).isEqualTo(new New());
        assertThat(ticket.pullEvents()).containsExactly(new TicketCreated(id, new TicketNumber("HD-004711"),
                new CustomerId("acme"), Category.NETWORK, Priority.HIGH, clock.instant()));
        assertThat(ticket.pullEvents()).isEmpty();
    }

    @Nested
    class Resolving {

        @Test
        void an_assigned_ticket_is_resolved_with_a_solution() {
            var ticket = aTicket().assignedTo("network", "agent-0815").build();

            ticket.resolve("  Restarted the router.  ", AGENT, clock.instant());

            assertThat(ticket.state()).isEqualTo(new Resolved(clock.instant(), "Restarted the router."));
            assertThat(ticket.pullEvents()).containsExactly(new TicketResolved(ticket.id(), ticket.customer(),
                    new TeamId("network"), AGENT, clock.instant()));
        }

        @Test
        void a_ticket_is_only_resolved_with_a_solution() {
            var ticket = aTicket().assignedTo("network", "agent-0815").build();

            assertThatThrownBy(() -> ticket.resolve(" ", AGENT, clock.instant()))
                    .isInstanceOf(SolutionRequired.class);
        }

        @Test
        void a_new_ticket_cannot_be_resolved() {
            var ticket = aTicket().build();

            assertThatThrownBy(() -> ticket.resolve("Fixed.", AGENT, clock.instant()))
                    .isInstanceOf(TicketNotAssigned.class);
        }

        @Test
        void a_ticket_waiting_for_the_customer_can_be_resolved_by_its_team() {
            var ticket = aTicket().assignedTo("network", "agent-0815").waitingForCustomerSince(clock.instant()).build();

            ticket.resolve("The customer fixed it.", AGENT, clock.instant());

            assertThat(ticket.pullEvents()).singleElement().isInstanceOf(TicketResolved.class)
                    .extracting(event -> ((TicketResolved) event).teamId()).isEqualTo(new TeamId("network"));
        }

        @Test
        void a_closed_ticket_cannot_be_resolved() {
            var ticket = aTicket().closedAt(clock.instant()).build();

            assertThatThrownBy(() -> ticket.resolve("Fixed.", AGENT, clock.instant()))
                    .isInstanceOf(TicketNotOpen.class);
        }
    }

    @Nested
    class Reopening {

        @Test
        void a_resolved_ticket_can_be_reopened_within_14_days() {
            var ticket = aTicket().assignedTo("network", "agent-0815").resolvedAt(clock.instant()).build();

            clock.advance(Duration.ofDays(14));
            ticket.reopen(clock.instant(), "Still broken");

            assertThat(ticket.state()).isEqualTo(new Assigned(new TeamId("network"), AGENT));
            assertThat(ticket.pullEvents()).containsExactly(new TicketReopened(ticket.id(), "Still broken", clock.instant()));
        }

        @Test
        void a_resolved_ticket_cannot_be_reopened_after_14_days() {
            var clock = MutableClock.at("2026-11-02T09:00:00Z");
            var ticket = aTicket().resolvedAt(clock.instant()).build();

            clock.advance(Duration.ofDays(15));

            assertThatThrownBy(() -> ticket.reopen(clock.instant(), "Still broken"))
                    .isInstanceOf(ReopenPeriodExpired.class);
        }

        @Test
        void a_ticket_that_is_not_resolved_cannot_be_reopened() {
            var ticket = aTicket().assignedTo("network", "agent-0815").build();

            assertThatThrownBy(() -> ticket.reopen(clock.instant(), "Why?"))
                    .isInstanceOf(TicketNotResolved.class);
        }
    }

    @Nested
    class Comments {

        @Test
        void the_first_answer_to_the_customer_is_the_first_response() {
            var ticket = aTicket().assignedTo("network", "agent-0815").build();

            ticket.addComment(byAgent("Checking the logs.", true));
            ticket.addComment(byAgent("We are on it.", false));
            ticket.addComment(byAgent("Still on it.", false));

            assertThat(ticket.pullEvents()).containsExactly(new FirstResponseGiven(ticket.id(), AGENT, clock.instant()));
        }

        @Test
        void a_customer_reply_ends_the_wait_and_returns_the_ticket_to_its_agent() {
            var ticket = aTicket().assignedTo("network", "agent-0815").waitingForCustomerSince(clock.instant()).build();
            clock.advance(Duration.ofHours(3));

            ticket.addComment(byCustomer("Here is the log file."));

            assertThat(ticket.state()).isEqualTo(new Assigned(new TeamId("network"), AGENT));
            assertThat(ticket.pullEvents()).containsExactly(new CustomerReplied(ticket.id(), clock.instant()));
        }

        @Test
        void an_agent_cannot_comment_on_a_resolved_ticket_but_the_customer_can() {
            var ticket = aTicket().resolvedAt(clock.instant()).build();

            assertThatThrownBy(() -> ticket.addComment(byAgent("One more thing.", false)))
                    .isInstanceOf(TicketNotOpen.class);
            ticket.addComment(byCustomer("Thank you!"));
            assertThat(ticket.comments()).hasSize(1);
        }

        @Test
        void a_customer_comment_is_never_internal() {
            assertThatThrownBy(() -> new Comment(new UserId("contact-1"), AuthorKind.CUSTOMER,
                    new CommentText("Secret"), clock.instant(), true))
                    .isInstanceOf(InvalidValue.class);
        }

        @Test
        void nobody_comments_on_a_closed_ticket() {
            var ticket = aTicket().closedAt(clock.instant()).build();

            assertThatThrownBy(() -> ticket.addComment(byCustomer("Hello?")))
                    .isInstanceOf(TicketNotOpen.class);
        }
    }

    @Nested
    class WaitingAndAssigning {

        @Test
        void an_assigned_ticket_waits_for_the_customer() {
            var ticket = aTicket().assignedTo("network", "agent-0815").build();

            ticket.waitForCustomer(clock.instant());

            assertThat(ticket.state()).isEqualTo(new WaitingForCustomer(clock.instant()));
            assertThat(ticket.pullEvents()).containsExactly(new TicketWaitingForCustomer(ticket.id(), clock.instant()));
        }

        @Test
        void a_new_ticket_cannot_wait_for_the_customer() {
            var ticket = aTicket().build();

            assertThatThrownBy(() -> ticket.waitForCustomer(clock.instant())).isInstanceOf(TicketNotAssigned.class);
        }

        @Test
        void a_reassignment_while_waiting_keeps_the_ticket_waiting_and_changes_who_gets_the_reply() {
            var ticket = aTicket().assignedTo("network", "agent-0815").waitingForCustomerSince(clock.instant()).build();

            ticket.assign(new TeamId("database"), new AgentId("agent-4711"));
            ticket.addComment(byCustomer("Here you go."));

            assertThat(ticket.state()).isEqualTo(new Assigned(new TeamId("database"), new AgentId("agent-4711")));
        }

        @Test
        void a_resolved_ticket_cannot_be_assigned() {
            var ticket = aTicket().resolvedAt(clock.instant()).build();

            assertThatThrownBy(() -> ticket.assign(new TeamId("database"), new AgentId("agent-4711")))
                    .isInstanceOf(TicketNotOpen.class);
        }
    }

    @Nested
    class Closing {

        @Test
        void a_resolved_ticket_is_closed() {
            var ticket = aTicket().resolvedAt(clock.instant()).build();
            clock.advance(Duration.ofDays(15));

            ticket.close(clock.instant());

            assertThat(ticket.state()).isEqualTo(new Closed(clock.instant(), "Restarted the router."));
            assertThat(ticket.pullEvents()).containsExactly(new TicketClosed(ticket.id(), clock.instant()));
        }

        @Test
        void an_open_ticket_cannot_be_closed() {
            var ticket = aTicket().assignedTo("network", "agent-0815").build();

            assertThatThrownBy(() -> ticket.close(clock.instant())).isInstanceOf(TicketNotResolved.class);
        }
    }

    @Nested
    class Attachments {

        @Test
        void a_ticket_has_at_most_ten_attachments() {
            var ticket = aTicket().withAttachments(10).build();

            assertThatThrownBy(ticket::checkAttachmentAllowed).isInstanceOf(AttachmentLimitReached.class);
        }

        @Test
        void a_resolved_ticket_takes_no_more_files() {
            var ticket = aTicket().resolvedAt(clock.instant()).build();

            assertThatThrownBy(ticket::checkAttachmentAllowed).isInstanceOf(TicketNotOpen.class);
        }
    }

    @Nested
    class Reclassifying {

        @Test
        void a_change_of_category_or_priority_is_recorded() {
            var ticket = aTicket().assignedTo("network", "agent-0815").build();

            ticket.reclassify(Category.SOFTWARE, Priority.HIGH, Optional.of(new TeamId("collaboration")), clock.instant());

            assertThat(ticket.category()).isEqualTo(Category.SOFTWARE);
            assertThat(ticket.pullEvents()).containsExactly(new TicketReclassified(ticket.id(), Category.SOFTWARE,
                    Priority.HIGH, Optional.of(new TeamId("collaboration")), clock.instant()));
        }

        @Test
        void nothing_is_recorded_when_nothing_changes() {
            var ticket = aTicket().assignedTo("network", "agent-0815").about(Category.NETWORK).build();

            ticket.reclassify(Category.NETWORK, ticket.priority(), Optional.of(new TeamId("network")), clock.instant());

            assertThat(ticket.pullEvents()).isEmpty();
        }
    }

    @Test
    void a_snapshot_restores_the_same_ticket() {
        var ticket = aTicket().assignedTo("network", "agent-0815").withAttachments(2).build();
        ticket.addComment(byAgent("We are on it.", false));

        var restored = Ticket.restore(ticket.snapshot());

        assertThat(restored.snapshot()).isEqualTo(ticket.snapshot());
        assertThat(restored.pullEvents()).isEmpty();
    }

    @Test
    void reopening_is_possible_until_the_end_of_the_period() {
        var resolvedAt = Instant.parse("2026-11-02T09:00:00Z");
        var ticket = aTicket().resolvedAt(resolvedAt).build();

        assertThat(ticket.canBeReopenedAt(resolvedAt.plus(Duration.ofDays(14)))).isTrue();
        assertThat(ticket.canBeReopenedAt(resolvedAt.plus(Duration.ofDays(14)).plusSeconds(1))).isFalse();
    }
}
