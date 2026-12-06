package com.example.helpdesk.customers.adapters.rest;

import com.example.helpdesk.customers.adapters.rest.CustomerRequests.ContactRequest;
import com.example.helpdesk.customers.adapters.rest.CustomerRequests.ContractRequest;
import com.example.helpdesk.customers.adapters.rest.CustomerRequests.RegisterCustomerRequest;
import com.example.helpdesk.customers.application.MaintainCustomers;
import com.example.helpdesk.customers.application.MaintainCustomers.Outcome;
import com.example.helpdesk.customers.domain.Customer;
import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.Channel;
import com.example.helpdesk.kernel.Permissions;
import com.example.helpdesk.kernel.Violation;
import com.example.helpdesk.platform.observability.InModule;
import com.example.helpdesk.platform.rest.Problems;
import com.example.helpdesk.platform.security.TokenActors;
import jakarta.annotation.security.RolesAllowed;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import jakarta.ws.rs.Consumes;
import jakarta.ws.rs.DELETE;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.POST;
import jakarta.ws.rs.PUT;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.PathParam;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.net.URI;
import java.util.List;
import java.util.Set;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.enums.SchemaType;
import org.eclipse.microprofile.openapi.annotations.media.Content;
import org.eclipse.microprofile.openapi.annotations.media.Schema;
import org.eclipse.microprofile.openapi.annotations.responses.APIResponse;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** Customers, contracts, and contacts, for the contract administrators. */
@Path("/api/customers")
@Tag(name = "Frontend")
@Produces(MediaType.APPLICATION_JSON)
@Consumes(MediaType.APPLICATION_JSON)
@InModule("customers")
public class CustomerResource {

    private final MaintainCustomers maintainCustomers;
    private final TokenActors tokens;

    CustomerResource(MaintainCustomers maintainCustomers, TokenActors tokens) {
        this.maintainCustomers = maintainCustomers;
        this.tokens = tokens;
    }

    @GET
    @RolesAllowed(Permissions.MAINTAIN_CONTRACTS)
    @Operation(summary = "All customers")
    @APIResponse(responseCode = "200", description = "The customers, by name",
            content = @Content(schema = @Schema(type = SchemaType.ARRAY, implementation = CustomerDetails.class)))
    public List<CustomerDetails> list() {
        return maintainCustomers.list(actor()).stream().map(CustomerDetails::from).toList();
    }

    @GET
    @Path("/{id}")
    @RolesAllowed(Permissions.MAINTAIN_CONTRACTS)
    @Operation(summary = "One customer with contract and contacts")
    @APIResponse(responseCode = "200", description = "The customer",
            content = @Content(schema = @Schema(implementation = CustomerDetails.class)))
    public Response get(@PathParam("id") String id) {
        return maintainCustomers.get(id, actor())
                .map(customer -> Response.ok(CustomerDetails.from(customer)).build())
                .orElseGet(() -> notFound(id));
    }

    @POST
    @RolesAllowed(Permissions.MAINTAIN_CONTRACTS)
    @Operation(summary = "Register a customer with a contract")
    @APIResponse(responseCode = "201", description = "The customer was registered",
            content = @Content(schema = @Schema(implementation = CustomerDetails.class)))
    public Response register(@Valid @NotNull RegisterCustomerRequest request) {
        return respond(maintainCustomers.register(request.id(), request.name(), request.contract().toInput(), actor()),
                true);
    }

    @PUT
    @Path("/{id}/contract")
    @RolesAllowed(Permissions.MAINTAIN_CONTRACTS)
    @Operation(summary = "Change a customer's contract")
    @APIResponse(responseCode = "200", description = "The contract was changed",
            content = @Content(schema = @Schema(implementation = CustomerDetails.class)))
    public Response changeContract(@PathParam("id") String id, @Valid @NotNull ContractRequest request) {
        return respond(maintainCustomers.changeContract(id, request.toInput(), actor()), false);
    }

    @POST
    @Path("/{id}/contacts")
    @RolesAllowed(Permissions.MAINTAIN_CONTRACTS)
    @Operation(summary = "Add a contact person to a customer")
    @APIResponse(responseCode = "200", description = "The contact was added",
            content = @Content(schema = @Schema(implementation = CustomerDetails.class)))
    public Response addContact(@PathParam("id") String id, @Valid @NotNull ContactRequest request) {
        return respond(maintainCustomers.addContact(id, request.user(), request.name(), request.email(), actor()),
                false);
    }

    @DELETE
    @Path("/{id}/contacts/{user}")
    @RolesAllowed(Permissions.MAINTAIN_CONTRACTS)
    @Operation(summary = "Erase a contact person; every module removes their personal data")
    @APIResponse(responseCode = "200", description = "The contact was erased",
            content = @Content(schema = @Schema(implementation = CustomerDetails.class)))
    public Response eraseContact(@PathParam("id") String id, @PathParam("user") String user) {
        return respond(maintainCustomers.eraseContact(id, user, actor()), false);
    }

    private Actor actor() {
        return tokens.current(Channel.WEB, Set.of());
    }

    private static Response respond(Outcome outcome, boolean created) {
        return switch (outcome) {
            case Outcome.Done(Customer customer) -> created
                    ? Response.created(URI.create("/api/customers/" + customer.id().value()))
                            .entity(CustomerDetails.from(customer)).build()
                    : Response.ok(CustomerDetails.from(customer)).build();
            case Outcome.NotFound(String id) -> notFound(id);
            case Outcome.NotAllowed(String reason) -> Problems.notAllowed(reason);
            case Outcome.Conflict(String id) -> Problems.changedInTheMeantime(
                    "Customer " + id + " was changed in the meantime. Load it again, and repeat your change.");
            case Outcome.Rejected(List<Violation> violations) -> Problems.invalid(violations);
        };
    }

    private static Response notFound(String id) {
        return Problems.notFound("customer-not-found", "There is no customer " + id + ".");
    }
}
