package com.example.helpdesk.platform.rest;

import io.quarkus.security.ForbiddenException;
import jakarta.ws.rs.core.Response;
import org.jboss.resteasy.reactive.server.ServerExceptionMapper;

/**
 * Answers a call without the required permission with Problem Details, like
 * every other refusal. A missing login (401) stays with Quarkus, because its
 * answer starts the login: a redirect for the browser, a challenge for agents.
 */
public class MissingPermissions {

    @ServerExceptionMapper
    public Response forbidden(ForbiddenException e) {
        return Problems.notAllowed("Your roles do not include the permission for this action.");
    }
}
