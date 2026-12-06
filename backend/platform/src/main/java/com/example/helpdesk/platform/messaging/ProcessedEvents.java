package com.example.helpdesk.platform.messaging;

import jakarta.persistence.EntityManager;
import java.sql.Timestamp;
import java.time.Clock;
import java.util.UUID;

/**
 * The events a module's consumers have processed, in the table
 * {@code processed_events} of the module's schema. A consumer calls
 * {@link #firstTime} in the same transaction as its change, so either both
 * are committed, or neither.
 */
public final class ProcessedEvents {

    private final EntityManager entityManager;
    private final Clock clock;

    public ProcessedEvents(EntityManager entityManager, Clock clock) {
        this.entityManager = entityManager;
        this.clock = clock;
    }

    /** Records the event for the consumer; false if it was processed before. */
    public boolean firstTime(String consumer, UUID eventId) {
        return entityManager.createNativeQuery("""
                insert into processed_events (consumer, event_id, processed_at)
                values (?1, ?2, ?3)
                on conflict do nothing""")
                .setParameter(1, consumer)
                .setParameter(2, eventId)
                .setParameter(3, Timestamp.from(clock.instant()))
                .executeUpdate() == 1;
    }
}
