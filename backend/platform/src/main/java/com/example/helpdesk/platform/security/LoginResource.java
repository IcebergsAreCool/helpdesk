package com.example.helpdesk.platform.security;

import io.quarkus.security.Authenticated;
import jakarta.ws.rs.GET;
import jakarta.ws.rs.Path;
import jakarta.ws.rs.QueryParam;
import jakarta.ws.rs.core.Response;
import java.net.URI;
import org.eclipse.microprofile.openapi.annotations.Operation;

/**
 * Where the web app sends the browser to log in. Without a session, Quarkus
 * sends the browser to Keycloak first; afterwards, this method sends it back
 * to the page the user wanted.
 */
@Path("/login")
public class LoginResource {

    @GET
    @Authenticated
    @Operation(hidden = true)
    public Response login(@QueryParam("returnTo") String returnTo) {
        return Response.seeOther(URI.create(safePath(returnTo))).build();
    }

    /**
     * Only a path within the application, so that the endpoint cannot send
     * users to another site: not {@code https://evil.example}, not
     * {@code //evil.example}, and not {@code /\evil.example}.
     */
    static String safePath(String returnTo) {
        if (returnTo == null || !returnTo.startsWith("/") || returnTo.startsWith("//")
                || returnTo.contains("\\") || returnTo.chars().anyMatch(Character::isISOControl)) {
            return "/";
        }
        return returnTo;
    }
}
