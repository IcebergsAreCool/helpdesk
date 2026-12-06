package com.example.helpdesk.platform.messaging;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/** An event on its way to Kafka: written in the change's transaction, published later by the relay. */
public record OutboxEntry(
        UUID eventId,
        String topic,
        String messageKey,
        String payload,
        Optional<String> traceparent,
        Instant createdAt) {

    /** An entry that carries the trace context of the current request. */
    public static OutboxEntry of(UUID eventId, String topic, String messageKey, String payload, Instant createdAt) {
        return new OutboxEntry(eventId, topic, messageKey, payload, TraceContexts.currentTraceparent(), createdAt);
    }
}
