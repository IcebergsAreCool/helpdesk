package com.example.helpdesk.tickets.application;

import static com.example.helpdesk.kernel.ActorBuilder.aContact;
import static com.example.helpdesk.kernel.ActorBuilder.aTeamLead;
import static com.example.helpdesk.kernel.ActorBuilder.anAgent;
import static com.example.helpdesk.tickets.domain.TicketBuilder.aTicket;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.DirectUnitOfWork;
import com.example.helpdesk.kernel.MutableClock;
import com.example.helpdesk.kernel.UserId;
import com.example.helpdesk.tickets.application.GetTicketOutcome.Found;
import com.example.helpdesk.tickets.application.GetTicketOutcome.NotFound;
import com.example.helpdesk.tickets.domain.AuthorKind;
import com.example.helpdesk.tickets.domain.Comment;
import com.example.helpdesk.tickets.domain.CommentText;
import java.time.Instant;
import org.junit.jupiter.api.Test;

class GetTicketTest {

    private final MutableClock clock = MutableClock.at("2026-11-02T09:00:00Z");
    private final InMemoryTickets tickets = new InMemoryTickets();
    private final RecordingAuditTrail audit = new RecordingAuditTrail();
    private final GetTicket getTicket = new GetTicketService(tickets, new InMemoryTriageSuggestions(),
            new InMemoryServiceLevelStatuses(), new TicketAccess(), audit, new DirectUnitOfWork(), clock);

    private static Comment comment(String text, boolean internal) {
        return new Comment(new UserId("agent-0815"), AuthorKind.AGENT, new CommentText(text),
                Instant.parse("2026-11-02T08:30:00Z"), internal);
    }

    @Test
    void a_contact_never_sees_internal_comments() {
        var ticket = tickets.store(aTicket().of("acme").assignedTo("network", "agent-0815")
                .withComment(comment("Looks like their firewall.", true))
                .withComment(comment("We are on it.", false)).build());

        var outcome = getTicket.get(ticket.number().value(), aContact("contact-1", "acme").build());

        assertThat(outcome).isInstanceOfSatisfying(Found.class, found ->
                assertThat(found.ticket().comments()).extracting(c -> c.text().value()).containsExactly("We are on it."));
    }

    @Test
    void the_actions_follow_from_the_actor_and_the_ticket() {
        var ticket = tickets.store(aTicket().assignedTo("network", "agent-0815").build());

        var agent = getTicket.get(ticket.number().value(), anAgent("agent-0815").inTeam("network").build());
        var lead = getTicket.get(ticket.number().value(), aTeamLead("lead-1").inTeam("database").build());

        assertThat(((Found) agent).ticket().actions()).containsExactlyInAnyOrder(
                TicketAction.COMMENT, TicketAction.COMMENT_INTERNALLY, TicketAction.ATTACH,
                TicketAction.WAIT_FOR_CUSTOMER, TicketAction.RESOLVE, TicketAction.FIND_SIMILAR);
        assertThat(((Found) lead).ticket().actions()).containsExactlyInAnyOrder(
                TicketAction.COMMENT, TicketAction.COMMENT_INTERNALLY, TicketAction.ATTACH,
                TicketAction.REASSIGN, TicketAction.FIND_SIMILAR);
    }

    @Test
    void a_contact_may_comment_but_not_internally_nor_look_for_similar_tickets() {
        var ticket = tickets.store(aTicket().of("acme").assignedTo("network", "agent-0815").build());

        var outcome = getTicket.get(ticket.number().value(), aContact("contact-1", "acme").build());

        assertThat(((Found) outcome).ticket().actions()).containsExactlyInAnyOrder(
                TicketAction.COMMENT, TicketAction.ATTACH);
    }

    @Test
    void reading_a_ticket_of_another_team_is_recorded() {
        var ticket = tickets.store(aTicket().assignedTo("network", "agent-0815").build());

        getTicket.get(ticket.number().value(), anAgent("agent-4711").inTeam("database").build());

        assertThat(audit.entries()).extracting(RecordingAuditTrail.Entry::action)
                .containsExactly("ticket.read-outside-own-teams");
    }

    @Test
    void anything_that_is_not_a_ticket_number_is_not_found() {
        var outcome = getTicket.get("../../etc/passwd", anAgent("agent-0815").build());

        assertThat(outcome).isEqualTo(new NotFound("../../etc/passwd"));
    }
}
