package com.example.helpdesk.platform.security;

import com.example.helpdesk.platform.rest.Problems;
import jakarta.ws.rs.container.ContainerRequestContext;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jboss.resteasy.reactive.server.ServerRequestFilter;

/**
 * Protects the session cookie against cross-site request forgery. A form on a
 * foreign page can make the browser send the cookie, but cannot add a custom
 * header; the web app adds {@code X-Requested-With} to every request.
 * Requests with a bearer token carry no cookie and are not affected.
 */
public class CrossSiteRequests {

    static final String SESSION_COOKIE = "q_session";
    private static final List<String> SAFE_METHODS = List.of("GET", "HEAD", "OPTIONS");

    @ServerRequestFilter
    public Optional<Response> rejectCrossSiteRequests(ContainerRequestContext request) {
        if (SAFE_METHODS.contains(request.getMethod())
                || !request.getUriInfo().getPath().startsWith("/api/")
                || !hasSessionCookie(request)
                || request.getHeaderString("X-Requested-With") != null) {
            return Optional.empty();
        }
        return Optional.of(Problems.problem(403, "cross-site-request", "Not allowed",
                "Requests of the web app must carry the header X-Requested-With.", List.of(), Map.of()));
    }

    private static boolean hasSessionCookie(ContainerRequestContext request) {
        return request.getCookies().keySet().stream().anyMatch(name -> name.startsWith(SESSION_COOKIE));
    }
}
