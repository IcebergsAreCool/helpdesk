package com.example.helpdesk.teams.adapters.rest;

import com.example.helpdesk.kernel.Channel;
import com.example.helpdesk.kernel.Permissions;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.Violation;
import com.example.helpdesk.platform.observability.InModule;
import com.example.helpdesk.platform.rest.Problems;
import com.example.helpdesk.teams.adapters.rest.TeamRequests.ReassignRequest;
import com.example.helpdesk.teams.adapters.rest.TeamRequests.SaveTeamRequest;
import com.example.helpdesk.teams.application.MaintainTeams;
import com.example.helpdesk.teams.application.MaintainTeams.SaveTeamCommand;
import com.example.helpdesk.teams.application.MaintainTeams.SaveTeamOutcome;
import com.example.helpdesk.teams.application.ReassignTicket;
import com.example.helpdesk.teams.application.ReassignTicket.ReassignOutcome;
import com.example.helpdesk.teams.application.RecordEscalation;
import com.example.helpdesk.teams.domain.Team;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.NotFoundException;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** Teams, their members, and moving tickets between them. */
@Path("/api")
@Tag(name = "Frontend")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@InModule("teams")
public class TeamResource {

    private final MaintainTeams maintainTeams;
    private final ReassignTicket reassignTicket;
    private final RecordEscalation escalations;
    private final TeamActors actors;

    TeamResource(MaintainTeams maintainTeams, ReassignTicket reassignTicket, RecordEscalation escalations,
                 TeamActors actors) {
        this.maintainTeams = maintainTeams;
        this.reassignTicket = reassignTicket;
        this.escalations = escalations;
        this.actors = actors;
    }

    @GET
    @Path("/teams")
    @RolesAllowed({Permissions.MAINTAIN_TEAMS, Permissions.REASSIGN_TICKETS})
    @Operation(summary = "All teams, for administrators and team leads")
    @APIResponse(responseCode = "200", description = "The teams, by name",
            content = @Content(schema = @Schema(type = SchemaType.ARRAY, implementation = TeamDetails.class)))
    public List<TeamDetails> list() {
        return maintainTeams.list(actors.current(Channel.WEB)).stream().map(TeamDetails::from).toList();
    }

    @PUT
    @Path("/teams/{id}")
    @RolesAllowed(Permissions.MAINTAIN_TEAMS)
    @Operation(summary = "Create or change a team")
    @APIResponse(responseCode = "200", description = "The team was saved",
            content = @Content(schema = @Schema(implementation = TeamDetails.class)))
    public Response save(@PathParam("id") String id, @Valid @NotNull SaveTeamRequest request) {
        var command = new SaveTeamCommand(id, request.name(), request.skills(), request.members(), request.customers());
        return switch (maintainTeams.save(command, actors.current(Channel.WEB))) {
            case SaveTeamOutcome.Saved(Team team) -> Response.ok(TeamDetails.from(team)).build();
            case SaveTeamOutcome.NotAllowed(String reason) -> Problems.notAllowed(reason);
            case SaveTeamOutcome.Rejected(List<Violation> violations) -> Problems.invalid(violations);
        };
    }

    @GET
    @Path("/teams/{id}/escalations")
    @RolesAllowed(Permissions.READ_TICKETS)
    @Operation(summary = "The latest deadlines at risk or missed in one of the user's teams")
    @APIResponse(responseCode = "200", description = "Up to fifty escalations, newest first",
            content = @Content(schema = @Schema(type = SchemaType.ARRAY, implementation = EscalationDetails.class)))
    public List<EscalationDetails> escalations(@PathParam("id") String id) {
        return escalations.latestFor(new TeamId(id), actors.current(Channel.WEB)).stream()
                .map(e -> new EscalationDetails(e.ticket().value(), e.agent().value(), e.deadline(), e.missed(), e.at()))
                .toList();
    }

    @POST
    @Path("/assignments/{ticketId}/reassign")
    @RolesAllowed(Permissions.REASSIGN_TICKETS)
    @Operation(summary = "Move a ticket to another team or agent")
    @APIResponse(responseCode = "200", description = "The ticket was moved",
            content = @Content(schema = @Schema(implementation = AssignmentDetails.class)))
    public Response reassign(@PathParam("ticketId") String ticketId, @Valid @NotNull ReassignRequest request) {
        var ticket = parse(ticketId);
        return switch (reassignTicket.reassign(ticket, request.team(), request.agent(), actors.current(Channel.WEB))) {
            case ReassignOutcome.Reassigned(TeamId team, var agent) ->
                    Response.ok(new AssignmentDetails(ticket.value(), team.value(), agent.value())).build();
            case ReassignOutcome.NotFound _ -> notFound(ticketId);
            case ReassignOutcome.NotAllowed(String reason) -> Problems.notAllowed(reason);
            case ReassignOutcome.Rejected(List<Violation> violations) -> Problems.invalid(violations);
        };
    }

    public record EscalationDetails(UUID ticketId, String agent, String deadline, boolean missed, Instant at) {}

    public record AssignmentDetails(UUID ticketId, String team, String agent) {}

    private static TicketId parse(String ticketId) {
        try {
            return new TicketId(UUID.fromString(ticketId));
        } catch (IllegalArgumentException e) {
            throw new NotFoundException(notFound(ticketId));
        }
    }

    private static Response notFound(String ticketId) {
        return Problems.notFound("assignment-not-found", "There is no assignment for ticket " + ticketId + ".");
    }
}
