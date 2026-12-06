package com.example.helpdesk.platform.security;

import com.example.helpdesk.kernel.Permission;
import io.quarkus.security.Authenticated;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.Produces;
import jakarta.ws.rs.core.MediaType;
import java.util.List;
import java.util.Optional;
import org.eclipse.microprofile.openapi.annotations.Operation;
import org.eclipse.microprofile.openapi.annotations.tags.Tag;

/** Tells the web app who is logged in, and what the user may do, so it can show only possible actions. */
@Path("/api/me")
@Tag(name = "Frontend")
public class MeResource {

    private final TokenActors actors;
    private final SecurityIdentity identity;

    MeResource(TokenActors actors, SecurityIdentity identity) {
        this.actors = actors;
        this.identity = identity;
    }

    @GET
    @Authenticated
    @Produces(MediaType.APPLICATION_JSON)
    @Operation(summary = "The logged-in user and their permissions")
    public Me me() {
        var permissions = Permission.fromRoles(identity.getRoles()).stream()
                .map(Permission::roleName)
                .sorted()
                .toList();
        return new Me(actors.user().value(), actors.name(), actors.organization(), permissions);
    }

    public record Me(String id, Optional<String> name, Optional<String> organization, List<String> permissions) {}
}
