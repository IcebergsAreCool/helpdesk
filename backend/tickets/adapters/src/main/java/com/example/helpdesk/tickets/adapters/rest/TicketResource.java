package com.example.helpdesk.tickets.adapters.rest;

import com.example.helpdesk.kernel.Channel;
import com.example.helpdesk.kernel.PageRequest;
import com.example.helpdesk.kernel.Permissions;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.Violation;
import com.example.helpdesk.platform.observability.InModule;
import com.example.helpdesk.platform.rest.ETags;
import com.example.helpdesk.platform.rest.Problems;
import com.example.helpdesk.tickets.application.AddComment;
import com.example.helpdesk.tickets.application.AddCommentCommand;
import com.example.helpdesk.tickets.application.AddCommentOutcome;
import com.example.helpdesk.tickets.application.CreateTicket;
import com.example.helpdesk.tickets.application.CreateTicketOutcome.Created;
import com.example.helpdesk.tickets.application.CreateTicketOutcome.Rejected;
import com.example.helpdesk.tickets.application.FindSimilarTickets;
import com.example.helpdesk.tickets.application.FindSimilarTicketsOutcome;
import com.example.helpdesk.tickets.application.FindTickets;
import com.example.helpdesk.tickets.application.GetTicket;
import com.example.helpdesk.tickets.application.GetTicketOutcome.Found;
import com.example.helpdesk.tickets.application.GetTicketOutcome.NotFound;
import com.example.helpdesk.tickets.application.ReopenTicket;
import com.example.helpdesk.tickets.application.ReopenTicketCommand;
import com.example.helpdesk.tickets.application.ReopenTicketOutcome;
import com.example.helpdesk.tickets.application.ResolveTicket;
import com.example.helpdesk.tickets.application.ResolveTicketCommand;
import com.example.helpdesk.tickets.application.ResolveTicketOutcome;
import com.example.helpdesk.tickets.application.ReviewSuggestion;
import com.example.helpdesk.tickets.application.ReviewSuggestionCommand;
import com.example.helpdesk.tickets.application.ReviewSuggestionOutcome;
import com.example.helpdesk.tickets.application.TicketFilter;
import com.example.helpdesk.tickets.application.TicketView;
import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketState;
import com.example.helpdesk.tickets.domain.TicketStatus;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DefaultValue;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.net.URI;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.headers.Header;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * The frontend API for tickets. Each method checks the format, builds the
 * actor, calls one use case, and translates its outcome. No business rule
 * lives here.
 */
@Path("/api/tickets")
@Tag(name = "Frontend")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@InModule("tickets")
public class TicketResource {

    static final int DEFAULT_PAGE_SIZE = 25;
    /** A filter value that stands for all states in which someone still works on the ticket. */
    static final String OPEN = "OPEN";
    static final Set<TicketStatus> OPEN_STATES =
            EnumSet.of(TicketStatus.NEW, TicketStatus.ASSIGNED, TicketStatus.WAITING_FOR_CUSTOMER);

    private final CreateTicket createTicket;
    private final GetTicket getTicket;
    private final FindTickets findTickets;
    private final AddComment addComment;
    private final ResolveTicket resolveTicket;
    private final ReopenTicket reopenTicket;
    private final ReviewSuggestion reviewSuggestion;
    private final FindSimilarTickets findSimilarTickets;
    private final TicketActors actors;

    TicketResource(CreateTicket createTicket, GetTicket getTicket, FindTickets findTickets, AddComment addComment,
                   ResolveTicket resolveTicket, ReopenTicket reopenTicket, ReviewSuggestion reviewSuggestion,
                   FindSimilarTickets findSimilarTickets, TicketActors actors) {
        this.createTicket = createTicket;
        this.getTicket = getTicket;
        this.findTickets = findTickets;
        this.addComment = addComment;
        this.resolveTicket = resolveTicket;
        this.reopenTicket = reopenTicket;
        this.reviewSuggestion = reviewSuggestion;
        this.findSimilarTickets = findSimilarTickets;
        this.actors = actors;
    }

    @POST
    @RolesAllowed(Permissions.CREATE_TICKETS)
    @Operation(summary = "Open a ticket for the user's organization")
    @APIResponse(responseCode = "201", description = "The ticket was opened",
            content = @Content(schema = @Schema(implementation = TicketCreatedResponse.class)))
    public Response create(@Valid @NotNull CreateTicketRequest request) {
        var outcome = createTicket.create(request.toCommand(), actors.current(Channel.WEB));
        return switch (outcome) {
            case Created(TicketNumber number) -> Response
                    .created(URI.create("/api/tickets/" + number.value()))
                    .entity(new TicketCreatedResponse(number.value()))
                    .build();
            case Rejected(List<Violation> violations) -> Problems.invalid(violations);
        };
    }

    @GET
    @RolesAllowed(Permissions.READ_TICKETS)
    @Operation(summary = "List the tickets the user may see, newest first")
    @APIResponse(responseCode = "200", description = "One page of tickets",
            content = @Content(schema = @Schema(implementation = TicketPage.class)))
    public Response list(@QueryParam("state") List<String> states,
                         @QueryParam("team") String team,
                         @QueryParam("after") String after,
                         @QueryParam("size") @DefaultValue("25") int size) {
        var violations = new ArrayList<Violation>();
        var statuses = EnumSet.noneOf(TicketStatus.class);
        for (var state : states) {
            var name = state.strip().toUpperCase(Locale.ROOT);
            if (name.equals(OPEN)) {
                statuses.addAll(OPEN_STATES);
                continue;
            }
            try {
                statuses.add(TicketStatus.valueOf(name));
            } catch (IllegalArgumentException e) {
                violations.add(new Violation("state", "state.unknown", "There is no state " + state + "."));
            }
        }
        if (size < 1 || size > PageRequest.MAX_SIZE) {
            violations.add(new Violation("size", "size.range",
                    "The size must be between 1 and " + PageRequest.MAX_SIZE + "."));
        }
        if (!violations.isEmpty()) {
            return Problems.malformed(violations);
        }
        var filter = new TicketFilter(statuses, Optional.ofNullable(team).filter(t -> !t.isBlank()).map(TeamId::new));
        var page = findTickets.find(filter, new PageRequest(Optional.ofNullable(after), size),
                actors.current(Channel.WEB));
        return Response.ok(TicketPage.from(page)).build();
    }

    @GET
    @Path("/{number}")
    @RolesAllowed(Permissions.READ_TICKETS)
    @Operation(summary = "One ticket, as the user may see it, with the actions the user may take")
    @APIResponse(responseCode = "200", description = "The ticket; its version is in the ETag",
            headers = @Header(name = "ETag", schema = @Schema(type = SchemaType.STRING)),
            content = @Content(schema = @Schema(implementation = TicketDetails.class)))
    public Response get(@PathParam("number") TicketNumber number) {
        return switch (getTicket.get(number.value(), actors.current(Channel.WEB))) {
            case Found(TicketView ticket) -> Response.ok(TicketDetails.from(ticket))
                    .tag(ETags.of(ticket.version()))
                    .build();
            case NotFound _ -> TicketProblems.notFound(number);
        };
    }

    @POST
    @Path("/{number}/comments")
    @RolesAllowed(Permissions.COMMENT_ON_TICKETS)
    @Operation(summary = "Comment on a ticket; an agent may wait for the customer's answer")
    @APIResponse(responseCode = "204", description = "The comment was added; the new version is in the ETag")
    public Response comment(@PathParam("number") TicketNumber number, @Valid @NotNull CommentRequest request) {
        var command = new AddCommentCommand(number, request.text(), request.internal(), request.waitForCustomer());
        return switch (addComment.add(command, actors.current(Channel.WEB))) {
            case AddCommentOutcome.Added(TicketNumber _, long version) ->
                    Response.noContent().tag(ETags.of(version)).build();
            case AddCommentOutcome.NotFound(TicketNumber n) -> TicketProblems.notFound(n);
            case AddCommentOutcome.NotAllowed(String reason) -> Problems.notAllowed(reason);
            case AddCommentOutcome.NotOpen(TicketNumber n, TicketState state) -> TicketProblems.notOpen(n, state);
            case AddCommentOutcome.Conflict(TicketNumber n) -> TicketProblems.changedInTheMeantime(n);
            case AddCommentOutcome.Rejected(List<Violation> violations) -> Problems.invalid(violations);
        };
    }

    @POST
    @Path("/{number}/resolve")
    @RolesAllowed(Permissions.RESOLVE_TICKETS)
    @Operation(summary = "Resolve a ticket with a solution")
    @APIResponse(responseCode = "204", description = "The ticket was resolved; the new version is in the ETag")
    public Response resolve(@PathParam("number") TicketNumber number,
                            @HeaderParam("If-Match") String ifMatch,
                            @Valid @NotNull ResolveRequest request) {
        if (ifMatch == null) {
            return Problems.preconditionRequired();
        }
        var command = new ResolveTicketCommand(number, request.solution(), ETags.version(ifMatch));
        return switch (resolveTicket.resolve(command, actors.current(Channel.WEB))) {
            case ResolveTicketOutcome.Done(TicketNumber _, long version) ->
                    Response.noContent().tag(ETags.of(version)).build();
            case ResolveTicketOutcome.NotFound(TicketNumber n) -> TicketProblems.notFound(n);
            case ResolveTicketOutcome.NotAllowed(String reason) -> Problems.notAllowed(reason);
            case ResolveTicketOutcome.NotOpen(TicketNumber n, TicketState state) -> TicketProblems.notOpen(n, state);
            case ResolveTicketOutcome.Conflict(TicketNumber n) -> TicketProblems.changedInTheMeantime(n);
            case ResolveTicketOutcome.Rejected(List<Violation> violations) -> Problems.invalid(violations);
        };
    }

    @POST
    @Path("/{number}/reopen")
    @RolesAllowed(Permissions.REOPEN_TICKETS)
    @Operation(summary = "Reopen a resolved ticket within fourteen days")
    @APIResponse(responseCode = "204", description = "The ticket was reopened; the new version is in the ETag")
    public Response reopen(@PathParam("number") TicketNumber number,
                           @HeaderParam("If-Match") String ifMatch,
                           @Valid @NotNull ReopenRequest request) {
        if (ifMatch == null) {
            return Problems.preconditionRequired();
        }
        var command = new ReopenTicketCommand(number, request.reason(), ETags.version(ifMatch));
        return switch (reopenTicket.reopen(command, actors.current(Channel.WEB))) {
            case ReopenTicketOutcome.Done(TicketNumber _, long version) ->
                    Response.noContent().tag(ETags.of(version)).build();
            case ReopenTicketOutcome.NotFound(TicketNumber n) -> TicketProblems.notFound(n);
            case ReopenTicketOutcome.NotAllowed(String reason) -> Problems.notAllowed(reason);
            case ReopenTicketOutcome.NotResolved(TicketNumber n, TicketState state) ->
                    TicketProblems.notResolved(n, state);
            case ReopenTicketOutcome.PeriodExpired(TicketNumber n, Instant deadline) ->
                    TicketProblems.reopenPeriodExpired(n, deadline);
            case ReopenTicketOutcome.Conflict(TicketNumber n) -> TicketProblems.changedInTheMeantime(n);
            case ReopenTicketOutcome.Rejected(List<Violation> violations) -> Problems.invalid(violations);
        };
    }

    @POST
    @Path("/{number}/suggestion/review")
    @RolesAllowed(Permissions.REVIEW_SUGGESTIONS)
    @Operation(summary = "Accept, change, or ignore the model's suggestion for a ticket")
    @APIResponse(responseCode = "204", description = "The review was recorded; the new version is in the ETag")
    public Response review(@PathParam("number") TicketNumber number,
                           @HeaderParam("If-Match") String ifMatch,
                           @Valid @NotNull ReviewRequest request) {
        if (ifMatch == null) {
            return Problems.preconditionRequired();
        }
        var command = new ReviewSuggestionCommand(number, request.category(), request.priority(),
                request.teamAccepted(), ETags.version(ifMatch));
        return switch (reviewSuggestion.review(command, actors.current(Channel.WEB))) {
            case ReviewSuggestionOutcome.Done(TicketNumber _, long version, var _) ->
                    Response.noContent().tag(ETags.of(version)).build();
            case ReviewSuggestionOutcome.NotFound(TicketNumber n) -> TicketProblems.notFound(n);
            case ReviewSuggestionOutcome.NotAllowed(String reason) -> Problems.notAllowed(reason);
            case ReviewSuggestionOutcome.NoSuggestion(TicketNumber n) -> TicketProblems.noSuggestion(n);
            case ReviewSuggestionOutcome.NotOpen(TicketNumber n, TicketState state) -> TicketProblems.notOpen(n, state);
            case ReviewSuggestionOutcome.Conflict(TicketNumber n) -> TicketProblems.changedInTheMeantime(n);
            case ReviewSuggestionOutcome.Rejected(List<Violation> violations) -> Problems.invalid(violations);
        };
    }

    @GET
    @Path("/{number}/similar")
    @RolesAllowed(Permissions.READ_TICKETS)
    @Operation(summary = "Solved tickets with a similar problem, for the helpdesk's staff")
    @APIResponse(responseCode = "200", description = "Up to five similar tickets",
            content = @Content(schema = @Schema(type = SchemaType.ARRAY, implementation = SimilarTicketDetails.class)))
    public Response similar(@PathParam("number") TicketNumber number) {
        return switch (findSimilarTickets.find(number, actors.current(Channel.WEB))) {
            case FindSimilarTicketsOutcome.Found found ->
                    Response.ok(found.tickets().stream().map(SimilarTicketDetails::from).toList()).build();
            case FindSimilarTicketsOutcome.NotFound(TicketNumber n) -> TicketProblems.notFound(n);
            case FindSimilarTicketsOutcome.NotAllowed(String reason) -> Problems.notAllowed(reason);
        };
    }
}
