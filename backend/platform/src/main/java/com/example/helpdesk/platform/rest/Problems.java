package com.example.helpdesk.platform.rest;

import com.example.helpdesk.kernel.Violation;
import io.opentelemetry.api.trace.Span;
import jakarta.ws.rs.core.Response;
import java.util.List;
import java.util.Map;

/**
 * Builds the error responses of all REST APIs, as Problem Details with the
 * media type {@code application/problem+json}. The same outcome always has
 * the same status and type, in every module.
 */
public final class Problems {

    public static final String MEDIA_TYPE = "application/problem+json";
    public static final String TYPE_BASE = "https://helpdesk.example.com/problems/";

    private Problems() {}

    /** 422: the request breaks business rules; every violation with its field. */
    public static Response invalid(List<Violation> violations) {
        return problem(422, "invalid-request", "The request breaks business rules", null, violations, Map.of());
    }

    /** 400: the request cannot be a valid request at all, for example a missing field. */
    public static Response malformed(List<Violation> violations) {
        return problem(400, "malformed-request", "The request is malformed", null, violations, Map.of());
    }

    /** 404, with a type such as {@code ticket-not-found}. */
    public static Response notFound(String type, String detail) {
        return problem(404, type, "Not found", detail, List.of(), Map.of());
    }

    /** 403: the caller may not do this, with the reason. */
    public static Response notAllowed(String reason) {
        return problem(403, "not-allowed", "Not allowed", reason, List.of(), Map.of());
    }

    /** 409: the request conflicts with the current state, for example of a closed ticket. */
    public static Response conflict(String type, String title, String detail, Map<String, Object> extensions) {
        return problem(409, type, title, detail, List.of(), extensions);
    }

    /** 412: the version in {@code If-Match} is no longer the current one. */
    public static Response changedInTheMeantime(String detail) {
        return problem(412, "changed-in-the-meantime", "Changed in the meantime", detail, List.of(), Map.of());
    }

    /** 428: a change without {@code If-Match}. */
    public static Response preconditionRequired() {
        return problem(428, "precondition-required", "The header If-Match is required",
                "Send the ETag of the version you saw in If-Match.", List.of(), Map.of());
    }

    /** 500: no details at all, only the trace ID to quote. */
    public static Response internalError() {
        var traceId = Span.current().getSpanContext().getTraceId();
        var problem = new Problem(TYPE_BASE + "internal-error", "Internal error", 500,
                "Something went wrong. Please quote the trace ID when you report it.", List.of(), traceId, Map.of());
        return Response.status(500).type(MEDIA_TYPE).entity(problem).build();
    }

    public static Response problem(int status, String type, String title, String detail,
                                   List<Violation> violations, Map<String, Object> extensions) {
        var problem = new Problem(TYPE_BASE + type, title, status, detail, violations, null, extensions);
        return Response.status(status).type(MEDIA_TYPE).entity(problem).build();
    }
}
