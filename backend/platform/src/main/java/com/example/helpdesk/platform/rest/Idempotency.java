package com.example.helpdesk.platform.rest;

import com.example.helpdesk.kernel.ClientId;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.persistence.EntityManager;
import jakarta.ws.rs.core.Response;
import java.net.URI;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.util.function.Supplier;

/**
 * Safe retries with an {@code Idempotency-Key} header. Each module creates one
 * with its own entity manager, because the keys live in the module's schema,
 * in the table {@code idempotency_keys}.
 */
public final class Idempotency {

    /** How long a key is remembered. */
    public static final Duration KEPT_FOR = Duration.ofHours(24);

    private final EntityManager entityManager;
    private final ObjectMapper json;
    private final Clock clock;

    public Idempotency(EntityManager entityManager, ObjectMapper json, Clock clock) {
        this.entityManager = entityManager;
        this.json = json;
        this.clock = clock;
    }

    /**
     * Runs the work once for a client's key. The work's use case joins this
     * transaction, so its change and the stored response are committed
     * together, or not at all. A repeated request receives the stored response.
     * Two requests with the same key at the same moment are serialized by the
     * table's primary key: the second waits for the first, and receives its answer.
     */
    public Response once(ClientId client, String key, Supplier<StoredResponse> work) {
        return QuarkusTransaction.requiringNew().call(() -> {
            var now = Timestamp.from(clock.instant());
            var inserted = entityManager.createNativeQuery("""
                    insert into idempotency_keys (client_id, idempotency_key, created_at)
                    values (?1, ?2, ?3)
                    on conflict do nothing""")
                    .setParameter(1, client.value())
                    .setParameter(2, key)
                    .setParameter(3, now)
                    .executeUpdate();
            if (inserted == 0) {
                return stored(client, key);
            }
            var response = work.get();
            var body = write(response.entity());
            entityManager.createNativeQuery("""
                    update idempotency_keys
                       set status = ?3, location = ?4, media_type = ?5, body = ?6
                     where client_id = ?1 and idempotency_key = ?2""")
                    .setParameter(1, client.value())
                    .setParameter(2, key)
                    .setParameter(3, response.status())
                    .setParameter(4, response.location().orElse(null))
                    .setParameter(5, response.mediaType())
                    .setParameter(6, body)
                    .executeUpdate();
            return toResponse(response.status(), response.location().orElse(null), response.mediaType(), body);
        });
    }

    /** Deletes keys older than {@link #KEPT_FOR}. Runs in the caller's transaction. */
    public int forgetOldKeys() {
        return entityManager.createNativeQuery("delete from idempotency_keys where created_at < ?1")
                .setParameter(1, Timestamp.from(clock.instant().minus(KEPT_FOR)))
                .executeUpdate();
    }

    private Response stored(ClientId client, String key) {
        var row = (Object[]) entityManager.createNativeQuery("""
                select status, location, media_type, body
                  from idempotency_keys
                 where client_id = ?1 and idempotency_key = ?2""")
                .setParameter(1, client.value())
                .setParameter(2, key)
                .getSingleResult();
        return toResponse(((Number) row[0]).intValue(), (String) row[1], (String) row[2], (String) row[3]);
    }

    private static Response toResponse(int status, String location, String mediaType, String body) {
        var response = Response.status(status).type(mediaType).entity(body);
        if (location != null) {
            response.location(URI.create(location));
        }
        return response.build();
    }

    private String write(Object entity) {
        try {
            return json.writeValueAsString(entity);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Cannot store the response for an idempotency key", e);
        }
    }
}
