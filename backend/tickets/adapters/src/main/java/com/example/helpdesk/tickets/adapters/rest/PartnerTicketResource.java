package com.example.helpdesk.tickets.adapters.rest;

import com.example.helpdesk.kernel.Channel;
import com.example.helpdesk.kernel.ClientId;
import com.example.helpdesk.kernel.Permissions;
import com.example.helpdesk.kernel.Violation;
import com.example.helpdesk.platform.observability.InModule;
import com.example.helpdesk.platform.rest.Idempotency;
import com.example.helpdesk.platform.rest.Problems;
import com.example.helpdesk.platform.rest.StoredResponse;
import com.example.helpdesk.tickets.application.CreateTicket;
import com.example.helpdesk.tickets.application.CreateTicketOutcome.Created;
import com.example.helpdesk.tickets.application.CreateTicketOutcome.Rejected;
import com.example.helpdesk.tickets.application.GetTicket;
import com.example.helpdesk.tickets.application.GetTicketOutcome.Found;
import com.example.helpdesk.tickets.application.GetTicketOutcome.NotFound;
import com.example.helpdesk.tickets.application.TicketView;
import com.example.helpdesk.tickets.domain.TicketNumber;
import io.micrometer.core.instrument.MeterRegistry;
import io.smallrye.common.annotation.Identifier;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.List;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/**
 * Version 1 of the partner API. It calls the same use cases as the frontend,
 * with the channel {@code PARTNER_API}, and offers safe retries with an
 * {@code Idempotency-Key}.
 */
@Path("/partner/v1/tickets")
@Tag(name = "Partner")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@InModule("tickets")
public class PartnerTicketResource {

    private final CreateTicket createTicket;
    private final GetTicket getTicket;
    private final Idempotency idempotency;
    private final TicketActors actors;
    private final MeterRegistry registry;

    PartnerTicketResource(CreateTicket createTicket, GetTicket getTicket, @Identifier("tickets") Idempotency idempotency,
                          TicketActors actors, MeterRegistry registry) {
        this.createTicket = createTicket;
        this.getTicket = getTicket;
        this.idempotency = idempotency;
        this.actors = actors;
        this.registry = registry;
    }

    @POST
    @RolesAllowed(Permissions.CREATE_TICKETS)
    @Operation(summary = "Open a ticket for the partner's customer")
    @APIResponse(responseCode = "201", description = "The ticket was opened; a repeated request receives the same answer",
            content = @Content(schema = @Schema(implementation = PartnerTicketCreated.class)))
    public Response create(@HeaderParam("Idempotency-Key") @NotBlank @Size(max = 100) String key,
                           @Valid @NotNull PartnerTicketRequest request) {
        var actor = actors.current(Channel.PARTNER_API);
        var client = count(actor.actingClient().orElse(new ClientId("unknown")));
        return idempotency.once(client, key, () ->
                switch (createTicket.create(request.toCommand(), actor)) {
                    case Created(TicketNumber number) -> StoredResponse.created(
                            "/partner/v1/tickets/" + number.value(), new PartnerTicketCreated(number.value()));
                    case Rejected(List<Violation> violations) -> StoredResponse.of(Problems.invalid(violations));
                });
    }

    @GET
    @Path("/{number}")
    @RolesAllowed(Permissions.READ_TICKETS)
    @Operation(summary = "The state of one of the partner's tickets")
    @APIResponse(responseCode = "200", description = "The ticket",
            content = @Content(schema = @Schema(implementation = PartnerTicket.class)))
    public Response get(@PathParam("number") TicketNumber number) {
        var actor = actors.current(Channel.PARTNER_API);
        count(actor.actingClient().orElse(new ClientId("unknown")));
        return switch (getTicket.get(number.value(), actor)) {
            case Found(TicketView ticket) -> Response.ok(PartnerTicket.from(ticket)).build();
            case NotFound _ -> TicketProblems.notFound(number);
        };
    }

    /** Who still uses version 1: the partner as a tag is fine, there are only a few dozen. */
    private ClientId count(ClientId client) {
        registry.counter("helpdesk.partner.requests", "partner", client.value(), "version", "v1").increment();
        return client;
    }
}
