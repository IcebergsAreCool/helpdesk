package com.example.helpdesk.servicelevels.adapters.rest;

import com.example.helpdesk.kernel.Channel;
import com.example.helpdesk.kernel.Permissions;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.platform.observability.InModule;
import com.example.helpdesk.platform.rest.Problems;
import com.example.helpdesk.platform.security.TokenActors;
import com.example.helpdesk.servicelevels.application.GetServiceLevel;
import com.example.helpdesk.servicelevels.application.GetServiceLevel.ServiceLevelView;
import jakarta.annotation.security.RolesAllowed;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.time.Duration;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

@Path("/api/service-levels")
@Tag(name = "Frontend")
@Produces(MediaType.APPLICATION_JSON)
@InModule("service-levels")
public class ServiceLevelResource {

    private final GetServiceLevel getServiceLevel;
    private final TokenActors tokens;

    ServiceLevelResource(GetServiceLevel getServiceLevel, TokenActors tokens) {
        this.getServiceLevel = getServiceLevel;
        this.tokens = tokens;
    }

    @GET
    @Path("/{ticketId}")
    @RolesAllowed(Permissions.READ_TICKETS)
    @Operation(summary = "How much of a ticket's targets is used, in business hours")
    @APIResponse(responseCode = "200", description = "The ticket's service level",
            content = @Content(schema = @Schema(implementation = ServiceLevelDetails.class)))
    public Response get(@PathParam("ticketId") String ticketId) {
        UUID id;
        try {
            id = UUID.fromString(ticketId);
        } catch (IllegalArgumentException e) {
            return notFound(ticketId);
        }
        return getServiceLevel.get(new TicketId(id), tokens.current(Channel.WEB, Set.of()))
                .map(view -> Response.ok(ServiceLevelDetails.from(view)).build())
                .orElseGet(() -> notFound(ticketId));
    }

    /** Durations as ISO-8601, such as {@code PT2H30M}; targets are null until the contract is known. */
    public record ServiceLevelDetails(String priority, boolean running, boolean paused, String used,
                                      Optional<String> responseTarget, Optional<String> resolutionTarget,
                                      boolean responded) {

        static ServiceLevelDetails from(ServiceLevelView view) {
            return new ServiceLevelDetails(view.priority(), view.running(), view.paused(), view.used().toString(),
                    view.responseTarget().map(Duration::toString),
                    view.resolutionTarget().map(Duration::toString), view.responded());
        }
    }

    private static Response notFound(String ticketId) {
        return Problems.notFound("service-level-not-found", "There is no service level for ticket " + ticketId + ".");
    }
}
