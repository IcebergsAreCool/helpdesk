package com.example.helpdesk.platform.messaging;

import jakarta.persistence.EntityManager;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;

/**
 * The outbox table of one module. Every method runs in the caller's
 * transaction, with the module's own entity manager, so an entry is
 * committed together with the change that caused it.
 */
public final class Outbox {

    private final String module;
    private final EntityManager entityManager;

    public Outbox(String module, EntityManager entityManager) {
        this.module = module;
        this.entityManager = entityManager;
    }

    public String module() {
        return module;
    }

    public void add(OutboxEntry entry) {
        entityManager.createNativeQuery("""
                insert into outbox (event_id, topic, message_key, payload, traceparent, created_at)
                values (?1, ?2, ?3, cast(?4 as jsonb), ?5, ?6)""")
                .setParameter(1, entry.eventId())
                .setParameter(2, entry.topic())
                .setParameter(3, entry.messageKey())
                .setParameter(4, entry.payload())
                .setParameter(5, entry.traceparent().orElse(null))
                .setParameter(6, Timestamp.from(entry.createdAt()))
                .executeUpdate();
    }

    /**
     * Takes a PostgreSQL advisory lock until the end of the transaction. Only
     * one instance of the application relays a module's outbox at a time, so
     * the order of the outbox is the order on Kafka.
     */
    boolean tryLock() {
        return (Boolean) entityManager.createNativeQuery("select pg_try_advisory_xact_lock(hashtext(?1))")
                .setParameter(1, "outbox:" + module)
                .getSingleResult();
    }

    @SuppressWarnings("unchecked")
    List<PendingEntry> unpublished(int limit) {
        List<Object[]> rows = entityManager.createNativeQuery("""
                select position, topic, message_key, cast(payload as text), traceparent
                  from outbox
                 where published_at is null
                 order by position
                 limit ?1""")
                .setParameter(1, limit)
                .getResultList();
        return rows.stream()
                .map(row -> new PendingEntry(((Number) row[0]).longValue(), (String) row[1], (String) row[2],
                        (String) row[3], (String) row[4]))
                .toList();
    }

    void markPublished(PendingEntry entry, Instant at) {
        entityManager.createNativeQuery("update outbox set published_at = ?2 where position = ?1")
                .setParameter(1, entry.position())
                .setParameter(2, Timestamp.from(at))
                .executeUpdate();
    }

    long pending() {
        return ((Number) entityManager.createNativeQuery("select count(*) from outbox where published_at is null")
                .getSingleResult()).longValue();
    }

    int deletePublishedBefore(Instant before) {
        return entityManager.createNativeQuery("delete from outbox where published_at < ?1")
                .setParameter(1, Timestamp.from(before))
                .executeUpdate();
    }

    record PendingEntry(long position, String topic, String messageKey, String payload, String traceparent) {}
}
