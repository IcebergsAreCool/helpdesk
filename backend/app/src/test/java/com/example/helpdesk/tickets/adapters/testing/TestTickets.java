package com.example.helpdesk.tickets.adapters.testing;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.Channel;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.Permission;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.UserId;
import com.example.helpdesk.tickets.application.AddComment;
import com.example.helpdesk.tickets.application.AddCommentCommand;
import com.example.helpdesk.tickets.application.AddCommentOutcome;
import com.example.helpdesk.tickets.application.CreateTicket;
import com.example.helpdesk.tickets.application.CreateTicketCommand;
import com.example.helpdesk.tickets.application.CreateTicketOutcome;
import com.example.helpdesk.tickets.application.RecordAssignment;
import com.example.helpdesk.tickets.application.Tickets;
import com.example.helpdesk.tickets.domain.TicketNumber;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Optional;
import java.util.Set;

/**
 * Creates tickets for tests through the module's use cases, never by
 * inserting rows behind its back, and returns the new ticket's number as text.
 */
@ApplicationScoped
public class TestTickets {

    private final CreateTicket createTicket;
    private final RecordAssignment recordAssignment;
    private final AddComment addComment;
    private final Tickets tickets;

    TestTickets(CreateTicket createTicket, RecordAssignment recordAssignment, AddComment addComment,
                Tickets tickets) {
        this.createTicket = createTicket;
        this.recordAssignment = recordAssignment;
        this.addComment = addComment;
        this.tickets = tickets;
    }

    /** A new ticket, opened by the contact {@code contact-<organization>}. */
    public String openFor(String organization) {
        var outcome = createTicket.create(new CreateTicketCommand("VPN is down",
                "Since this morning, nobody in Hamburg can connect.", "NETWORK", "NORMAL"), contactOf(organization));
        if (!(outcome instanceof CreateTicketOutcome.Created(TicketNumber number))) {
            throw new IllegalStateException("The test ticket was not created: " + outcome);
        }
        return number.value();
    }

    /** The ticket's ID, which other modules use. */
    public String idOf(String number) {
        return QuarkusTransaction.requiringNew()
                .call(() -> tickets.byNumber(new TicketNumber(number)).orElseThrow().id().value().toString());
    }

    /** A ticket of acme, assigned as if the Teams module had chosen the team and agent. */
    public String assignedTo(String team, String agent) {
        var number = openFor("acme");
        var ticket = QuarkusTransaction.requiringNew()
                .call(() -> tickets.byNumber(new TicketNumber(number)).orElseThrow());
        recordAssignment.record(ticket.id(), new TeamId(team), new AgentId(agent), Actor.forEvent("teams"));
        return number;
    }

    /** A comment by acme's contact, which changes the ticket and its version. */
    public void addCommentAsCustomer(String number, String text) {
        var outcome = addComment.add(new AddCommentCommand(new TicketNumber(number), text, false, false),
                contactOf("acme"));
        if (!(outcome instanceof AddCommentOutcome.Added)) {
            throw new IllegalStateException("The test comment was not added: " + outcome);
        }
    }

    private static Actor contactOf(String organization) {
        return new Actor(new UserId("contact-" + organization), Optional.of(new CustomerId(organization)),
                Set.of(Permission.CREATE_TICKETS, Permission.READ_TICKETS, Permission.COMMENT_ON_TICKETS),
                Set.of(), Channel.WEB, Optional.empty());
    }
}
