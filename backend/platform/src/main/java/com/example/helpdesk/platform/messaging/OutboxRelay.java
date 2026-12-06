package com.example.helpdesk.platform.messaging;

import com.example.helpdesk.platform.observability.ErrorCodes;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.Tags;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.smallrye.reactive.messaging.MutinyEmitter;
import io.smallrye.reactive.messaging.TracingMetadata;
import io.smallrye.reactive.messaging.kafka.api.OutgoingKafkaRecordMetadata;
import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import org.eclipse.microprofile.reactive.messaging.Message;
import org.jboss.logging.Logger;
import org.jboss.logging.MDC;

/**
 * Publishes one module's outbox to Kafka, in order, and marks the entries as
 * published. Each module creates one with its own outbox and its own channel;
 * {@link OutboxSchedule} runs all of them.
 */
public final class OutboxRelay {

    private static final Logger LOG = Logger.getLogger(OutboxRelay.class);
    private static final int BATCH = 100;
    private static final Duration KEPT_FOR = Duration.ofDays(7);

    private final Outbox outbox;
    private final MutinyEmitter<String> emitter;
    private final Clock clock;
    private final AtomicLong pending = new AtomicLong();

    public OutboxRelay(Outbox outbox, MutinyEmitter<String> emitter, Clock clock, MeterRegistry registry) {
        this.outbox = outbox;
        this.emitter = emitter;
        this.clock = clock;
        registry.gauge("helpdesk.outbox.pending", Tags.of("module", outbox.module()), pending);
    }

    public String module() {
        return outbox.module();
    }

    /** Sends the next batch. If Kafka cannot be reached, nothing is marked, and the next run tries again. */
    public void relay() {
        MDC.put("module", outbox.module());
        try {
            QuarkusTransaction.requiringNew().run(() -> {
                if (!outbox.tryLock()) {
                    return;   // another instance is relaying right now
                }
                var batch = outbox.unpublished(BATCH);
                try {
                    for (var entry : batch) {
                        emitter.sendMessageAndAwait(toMessage(entry));
                        outbox.markPublished(entry, clock.instant());
                    }
                } catch (RuntimeException e) {
                    ErrorCodes.error(LOG, ErrorCodes.KAFKA_UNAVAILABLE, e,
                            "The outbox relay could not publish %d events", batch.size());
                    throw e;
                }
                pending.set(outbox.pending());
            });
        } finally {
            MDC.remove("module");
        }
    }

    /** Deletes entries published more than seven days ago. */
    public int cleanUp() {
        return QuarkusTransaction.requiringNew().call(() -> outbox.deletePublishedBefore(clock.instant().minus(KEPT_FOR)));
    }

    private static Message<String> toMessage(Outbox.PendingEntry entry) {
        // The stored trace context becomes the parent of the Kafka connector's span, and the
        // connector writes it into the record's traceparent header for the consumers.
        return Message.of(entry.payload())
                .addMetadata(OutgoingKafkaRecordMetadata.<String>builder()
                        .withTopic(entry.topic())
                        .withKey(entry.messageKey())
                        .build())
                .addMetadata(TracingMetadata.withCurrent(TraceContexts.fromTraceparent(entry.traceparent())));
    }
}
