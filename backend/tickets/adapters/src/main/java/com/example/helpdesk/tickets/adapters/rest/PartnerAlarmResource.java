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
import com.example.helpdesk.tickets.application.CreateTicketCommand;
import com.example.helpdesk.tickets.application.CreateTicketOutcome.Created;
import com.example.helpdesk.tickets.application.CreateTicketOutcome.Rejected;
import com.example.helpdesk.tickets.domain.TicketNumber;
import io.micrometer.core.instrument.MeterRegistry;
import io.smallrye.common.annotation.Identifier;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.HeaderParam;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.Path;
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
 * An anti-corruption layer: translates a monitoring alarm's severity and host
 * names into a ticket's priority, category, and description, and then calls
 * the same use case as every other way in.
 */
@Path("/partner/v1/alarms")
@Tag(name = "Partner")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@InModule("tickets")
public class PartnerAlarmResource {

    private final CreateTicket createTicket;
    private final Idempotency idempotency;
    private final TicketActors actors;
    private final MeterRegistry registry;

    PartnerAlarmResource(CreateTicket createTicket, @Identifier("tickets") Idempotency idempotency, TicketActors actors,
                         MeterRegistry registry) {
        this.createTicket = createTicket;
        this.idempotency = idempotency;
        this.actors = actors;
        this.registry = registry;
    }

    @POST
    @RolesAllowed(Permissions.CREATE_TICKETS)
    @Operation(summary = "Open a ticket for an alarm of the partner's monitoring")
    @APIResponse(responseCode = "201", description = "A ticket was opened for the alarm",
            content = @Content(schema = @Schema(implementation = PartnerTicketCreated.class)))
    public Response raise(@HeaderParam("Idempotency-Key") @NotBlank @Size(max = 100) String key,
                          @Valid @NotNull PartnerAlarm alarm) {
        var actor = actors.current(Channel.PARTNER_API);
        var client = actor.actingClient().orElse(new ClientId("unknown"));
        registry.counter("helpdesk.partner.requests", "partner", client.value(), "version", "v1").increment();
        return idempotency.once(client, key, () ->
                switch (createTicket.create(toCommand(alarm), actor)) {
                    case Created(TicketNumber number) -> StoredResponse.created(
                            "/partner/v1/tickets/" + number.value(), new PartnerTicketCreated(number.value()));
                    case Rejected(List<Violation> violations) -> StoredResponse.of(Problems.invalid(violations));
                });
    }

    static CreateTicketCommand toCommand(PartnerAlarm alarm) {
        var priority = switch (alarm.severity()) {
            case "critical" -> "CRITICAL";
            case "major" -> "HIGH";
            case "minor" -> "NORMAL";
            default -> "LOW";
        };
        var category = alarm.severity().equals("critical") || alarm.severity().equals("major") ? "OUTAGE" : "OTHER";
        var title = shorten(alarm.check() + " failed on " + alarm.host(), 200);
        var description = """
                The partner's monitoring raised an alarm.

                Severity: %s
                Host: %s
                Check: %s

                %s""".formatted(alarm.severity(), alarm.host(), alarm.check(),
                alarm.message().isBlank() ? "(no message)" : alarm.message());
        return new CreateTicketCommand(title, description, category, priority);
    }

    private static String shorten(String text, int length) {
        return text.length() <= length ? text : text.substring(0, length - 1) + "…";
    }
}
