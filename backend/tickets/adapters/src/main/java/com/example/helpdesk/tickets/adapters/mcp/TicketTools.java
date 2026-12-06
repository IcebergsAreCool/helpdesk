package com.example.helpdesk.tickets.adapters.mcp;

import com.example.helpdesk.kernel.Channel;
import com.example.helpdesk.kernel.InvalidValue;
import com.example.helpdesk.kernel.PageRequest;
import com.example.helpdesk.kernel.Permissions;
import com.example.helpdesk.kernel.Violation;
import com.example.helpdesk.platform.mcp.Violations;
import com.example.helpdesk.platform.observability.InModule;
import com.example.helpdesk.tickets.adapters.mcp.AgentTicket.AgentTicketSummary;
import com.example.helpdesk.tickets.adapters.rest.TicketActors;
import com.example.helpdesk.tickets.application.AddComment;
import com.example.helpdesk.tickets.application.AddCommentCommand;
import com.example.helpdesk.tickets.application.AddCommentOutcome;
import com.example.helpdesk.tickets.application.CreateTicket;
import com.example.helpdesk.tickets.application.CreateTicketCommand;
import com.example.helpdesk.tickets.application.CreateTicketOutcome.Created;
import com.example.helpdesk.tickets.application.CreateTicketOutcome.Rejected;
import com.example.helpdesk.tickets.application.FindTickets;
import com.example.helpdesk.tickets.application.GetTicket;
import com.example.helpdesk.tickets.application.GetTicketOutcome.Found;
import com.example.helpdesk.tickets.application.GetTicketOutcome.NotFound;
import com.example.helpdesk.tickets.application.TicketFilter;
import com.example.helpdesk.tickets.application.TicketView;
import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketState;
import com.example.helpdesk.tickets.domain.TicketStatus;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkiverse.mcp.server.TextContent;
import io.quarkiverse.mcp.server.Tool;
import io.quarkiverse.mcp.server.ToolArg;
import io.quarkiverse.mcp.server.ToolCallException;
import io.quarkiverse.mcp.server.ToolResponse;
import jakarta.annotation.security.RolesAllowed;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * The MCP tools of the Tickets module. Their reader is a model that has never
 * seen the application: the descriptions say when to use a tool and what its
 * arguments look like, the results are small, and the errors say how to do
 * better.
 */
@InModule("tickets")
public class TicketTools {

    private static final Set<TicketStatus> OPEN =
            EnumSet.of(TicketStatus.NEW, TicketStatus.ASSIGNED, TicketStatus.WAITING_FOR_CUSTOMER);

    private final CreateTicket createTicket;
    private final GetTicket getTicket;
    private final FindTickets findTickets;
    private final AddComment addComment;
    private final TicketActors actors;
    private final ObjectMapper json;

    TicketTools(CreateTicket createTicket, GetTicket getTicket, FindTickets findTickets, AddComment addComment,
                TicketActors actors, ObjectMapper json) {
        this.createTicket = createTicket;
        this.getTicket = getTicket;
        this.findTickets = findTickets;
        this.addComment = addComment;
        this.actors = actors;
        this.json = json;
    }

    @Tool(name = "find_tickets", description = """
            Lists tickets of the user's organization, newest first, with their number, title, \
            state, and priority. Use it to find a ticket the user talks about, or to see what is \
            still open. To read one ticket with its comments, use get_ticket.""")
    @RolesAllowed(Permissions.READ_TICKETS)
    public ToolResponse findTickets(
            @ToolArg(description = "Which tickets: OPEN for those still being worked on, ALL for every ticket, "
                    + "or one state: NEW, ASSIGNED, WAITING_FOR_CUSTOMER, RESOLVED, CLOSED", defaultValue = "OPEN")
            String state,
            @ToolArg(description = "How many tickets to return, 1 to 50", defaultValue = "10")
            int limit) throws JsonProcessingException {
        var states = switch (state.strip().toUpperCase(Locale.ROOT)) {
            case "OPEN" -> OPEN;
            case "ALL" -> Set.<TicketStatus>of();
            default -> {
                try {
                    yield Set.of(TicketStatus.valueOf(state.strip().toUpperCase(Locale.ROOT)));
                } catch (IllegalArgumentException e) {
                    throw new ToolCallException("There is no state " + state
                            + ". Use OPEN, ALL, NEW, ASSIGNED, WAITING_FOR_CUSTOMER, RESOLVED, or CLOSED.");
                }
            }
        };
        if (limit < 1 || limit > 50) {
            throw new ToolCallException("The limit must be between 1 and 50.");
        }
        var page = findTickets.find(new TicketFilter(states, Optional.empty()), PageRequest.first(limit),
                actors.current(Channel.MCP));
        var tickets = page.items().stream().map(AgentTicketSummary::from).toList();
        return ToolResponse.success(new TextContent(json.writeValueAsString(tickets)));
    }

    @Tool(name = "get_ticket", description = """
            Returns one ticket of the user's organization with its state, its \
            assigned team, and the comments the user may see.""")
    @RolesAllowed(Permissions.READ_TICKETS)
    public ToolResponse getTicket(
            @ToolArg(description = "The ticket number, for example HD-004711") String number)
            throws JsonProcessingException {
        return switch (getTicket.get(number, actors.current(Channel.MCP))) {
            case Found(TicketView ticket) -> ToolResponse.success(
                    new TextContent(json.writeValueAsString(AgentTicket.from(ticket))));
            case NotFound _ -> throw new ToolCallException(
                    "There is no ticket " + number + " that this user may see.");
        };
    }

    @Tool(name = "create_ticket", description = """
            Opens a new support ticket for the user's organization. Use it only when \
            the user reports a new problem. To add information to an existing ticket, \
            use add_comment instead. Returns the number of the new ticket.""")
    @RolesAllowed(Permissions.CREATE_TICKETS)
    public String createTicket(
            @ToolArg(description = "A short summary of the problem, 5 to 200 characters")
            String title,
            @ToolArg(description = "What happened, what the user expected, and any error messages")
            String description,
            @ToolArg(description = "One of NETWORK, HARDWARE, SOFTWARE, ACCOUNT, OUTAGE, OTHER")
            String category,
            @ToolArg(description = "One of LOW, NORMAL, HIGH, CRITICAL. CRITICAL is only "
                    + "accepted for outages or premium contracts.", defaultValue = "NORMAL")
            String priority) {
        var command = new CreateTicketCommand(title, description, category, priority);
        return switch (createTicket.create(command, actors.current(Channel.MCP))) {
            case Created(TicketNumber number) -> "Created ticket " + number.value() + ".";
            case Rejected(List<Violation> violations) -> throw new ToolCallException(
                    "The ticket was not created. " + Violations.describe(violations));
        };
    }

    @Tool(name = "add_comment", description = """
            Adds a comment to an existing ticket of the user's organization, for example \
            an answer to the agent's question or new information about the problem. \
            The support agents see it at once.""")
    @RolesAllowed(Permissions.COMMENT_ON_TICKETS)
    public String addComment(
            @ToolArg(description = "The ticket number, for example HD-004711") String number,
            @ToolArg(description = "The text of the comment, written for the support agent") String text) {
        var ticket = parse(number);
        var command = new AddCommentCommand(ticket, text, false, false);
        return switch (addComment.add(command, actors.current(Channel.MCP))) {
            case AddCommentOutcome.Added(TicketNumber n, long _) -> "Added the comment to ticket " + n.value() + ".";
            case AddCommentOutcome.NotFound _ -> throw new ToolCallException(
                    "There is no ticket " + number + " that this user may see.");
            case AddCommentOutcome.NotAllowed(String reason) -> throw new ToolCallException(reason);
            case AddCommentOutcome.NotOpen(TicketNumber n, TicketState state) -> throw new ToolCallException(
                    "Ticket " + n.value() + " is " + TicketStatus.of(state).name().toLowerCase(Locale.ROOT).replace('_', ' ')
                            + " and takes no more comments. If the problem is back, create a new ticket.");
            case AddCommentOutcome.Conflict _ -> throw new ToolCallException(
                    "The ticket was changed at the same moment. Try again.");
            case AddCommentOutcome.Rejected(List<Violation> violations) -> throw new ToolCallException(
                    "The comment was not added. " + Violations.describe(violations));
        };
    }

    private static TicketNumber parse(String number) {
        try {
            return new TicketNumber(number == null ? "" : number.strip());
        } catch (InvalidValue e) {
            throw new ToolCallException("There is no ticket " + number + ". Ticket numbers look like HD-004711.");
        }
    }
}
