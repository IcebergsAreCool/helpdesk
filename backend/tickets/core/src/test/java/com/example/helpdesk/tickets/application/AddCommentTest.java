package com.example.helpdesk.tickets.application;

import static com.example.helpdesk.kernel.ActorBuilder.aContact;
import static com.example.helpdesk.kernel.ActorBuilder.anAgent;
import static com.example.helpdesk.tickets.domain.TicketBuilder.aTicket;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.DirectUnitOfWork;
import com.example.helpdesk.kernel.MutableClock;
import com.example.helpdesk.tickets.application.AddCommentOutcome.Added;
import com.example.helpdesk.tickets.application.AddCommentOutcome.NotAllowed;
import com.example.helpdesk.tickets.application.AddCommentOutcome.NotFound;
import com.example.helpdesk.tickets.application.AddCommentOutcome.Rejected;
import com.example.helpdesk.tickets.domain.FirstResponseGiven;
import com.example.helpdesk.tickets.domain.TicketWaitingForCustomer;
import com.example.helpdesk.tickets.domain.WaitingForCustomer;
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
}
