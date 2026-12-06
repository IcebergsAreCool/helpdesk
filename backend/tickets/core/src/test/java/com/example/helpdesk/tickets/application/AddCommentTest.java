package com.example.helpdesk.tickets.application;

import static com.example.helpdesk.kernel.ActorBuilder.aContact;
import static com.example.helpdesk.kernel.ActorBuilder.anAgent;
import static com.example.helpdesk.tickets.domain.TicketBuilder.aTicket;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.DirectUnitOfWork;
import com.example.helpdesk.kernel.MutableClock;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UserId;
import com.example.helpdesk.tickets.application.AddCommentOutcome.Added;
import com.example.helpdesk.tickets.application.AddCommentOutcome.NotAllowed;
import com.example.helpdesk.tickets.application.AddCommentOutcome.NotFound;
import com.example.helpdesk.tickets.application.AddCommentOutcome.Rejected;
import com.example.helpdesk.tickets.domain.AuthorKind;
import com.example.helpdesk.tickets.domain.Comment;
import com.example.helpdesk.tickets.domain.CommentText;
import com.example.helpdesk.tickets.domain.FirstResponseGiven;
import com.example.helpdesk.tickets.domain.Ticket;
import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketWaitingForCustomer;
import com.example.helpdesk.tickets.domain.WaitingForCustomer;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class AddCommentTest {

    private final MutableClock clock = MutableClock.at("2026-11-02T09:00:00Z");
    private final InMemoryTickets tickets = new InMemoryTickets();
    private final RecordingTicketEvents events = new RecordingTicketEvents();
    private final AddComment addComment = new AddCommentService(tickets, events, new TicketAccess(),
            new NoAuditTrail(), new DirectUnitOfWork(), clock);

    @Test
    void an_agent_answers_and_waits_for_the_customer() {
        var ticket = tickets.store(aTicket().assignedTo("network", "agent-0815").build());

        var outcome = addComment.add(new AddCommentCommand(ticket.number(), "Which VPN client do you use?", false, true),
                anAgent("agent-0815").inTeam("network").build());

        assertThat(outcome).isInstanceOf(Added.class);
        assertThat(tickets.byNumber(ticket.number()).orElseThrow().state()).isInstanceOf(WaitingForCustomer.class);
        assertThat(events.published()).hasExactlyElementsOfTypes(FirstResponseGiven.class, TicketWaitingForCustomer.class);
    }

    @Test
    void a_contact_cannot_write_internal_comments() {
        var ticket = tickets.store(aTicket().of("acme").build());

        var outcome = addComment.add(new AddCommentCommand(ticket.number(), "Psst", true, false),
                aContact("contact-1", "acme").build());

        assertThat(outcome).isInstanceOfSatisfying(Rejected.class, rejected ->
                assertThat(rejected.violations()).extracting(v -> v.code()).containsExactly("comment.internal-by-customer"));
    }

    @Test
    void a_contact_cannot_comment_on_another_organizations_ticket() {
        var ticket = tickets.store(aTicket().of("globex").build());

        var outcome = addComment.add(new AddCommentCommand(ticket.number(), "Hello", false, false),
                aContact("contact-1", "acme").build());

        assertThat(outcome).isEqualTo(new NotFound(ticket.number()));
    }

    @Test
    void only_the_assigned_team_may_wait_for_the_customer() {
        var ticket = tickets.store(aTicket().assignedTo("network", "agent-0815").build());

        var outcome = addComment.add(new AddCommentCommand(ticket.number(), "Please send logs.", false, true),
                anAgent("agent-4711").inTeam("database").build());

        assertThat(outcome).isInstanceOf(NotAllowed.class);
    }

    @Test
    void a_change_in_the_meantime_does_not_lose_the_comment() {
        var ticket = tickets.store(aTicket().of("acme").assignedTo("network", "agent-0815").build());
        var addCommentDuringAChange = new AddCommentService(new ChangedOnceInTheMeantime(tickets), events,
                new TicketAccess(), new NoAuditTrail(), new DirectUnitOfWork(), clock);

        var outcome = addCommentDuringAChange.add(new AddCommentCommand(ticket.number(), "Still broken", false, false),
                aContact("contact-1", "acme").build());

        assertThat(outcome).isInstanceOf(Added.class);
        assertThat(tickets.byNumber(ticket.number()).orElseThrow().comments())
                .extracting(comment -> comment.text().value()).containsExactly("We are on it.", "Still broken");
    }

    /** Lets an agent comment on the ticket between the use case's loading and saving it, once. */
    private final class ChangedOnceInTheMeantime implements Tickets {

        private final InMemoryTickets delegate;
        private boolean changed;

        ChangedOnceInTheMeantime(InMemoryTickets delegate) {
            this.delegate = delegate;
        }

        @Override
        public long update(Ticket ticket) {
            if (!changed) {
                changed = true;
                var other = delegate.byId(ticket.id()).orElseThrow();
                other.addComment(new Comment(new UserId("agent-0815"), AuthorKind.AGENT,
                        new CommentText("We are on it."), clock.instant(), false));
                delegate.update(other);
            }
            return delegate.update(ticket);
        }

        @Override
        public TicketId nextId() {
            return delegate.nextId();
        }

        @Override
        public TicketNumber nextNumber() {
            return delegate.nextNumber();
        }

        @Override
        public Optional<Ticket> byNumber(TicketNumber number) {
            return delegate.byNumber(number);
        }

        @Override
        public Optional<Ticket> byId(TicketId id) {
            return delegate.byId(id);
        }

        @Override
        public void add(Ticket ticket) {
            delegate.add(ticket);
        }
    }
}
