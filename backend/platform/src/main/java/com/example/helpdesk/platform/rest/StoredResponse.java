package com.example.helpdesk.platform.rest;

import jakarta.ws.rs.core.MediaType;
import jakarta.ws.rs.core.Response;
import java.util.Optional;

/**
 * A response that can be stored with an idempotency key and returned again
 * for a repeated request. The entity is any object that Jackson can write.
 */
public record StoredResponse(int status, Optional<String> location, String mediaType, Object entity) {

    public static StoredResponse created(String location, Object entity) {
        return new StoredResponse(201, Optional.of(location), MediaType.APPLICATION_JSON, entity);
    }

    public static StoredResponse ok(Object entity) {
        return new StoredResponse(200, Optional.empty(), MediaType.APPLICATION_JSON, entity);
    }

    /** Stores a response built elsewhere, such as a problem from {@link Problems}. */
    public static StoredResponse of(Response response) {
        var type = response.getMediaType() == null ? MediaType.APPLICATION_JSON : response.getMediaType().toString();
        return new StoredResponse(response.getStatus(), Optional.empty(), type, response.getEntity());
    }
}
