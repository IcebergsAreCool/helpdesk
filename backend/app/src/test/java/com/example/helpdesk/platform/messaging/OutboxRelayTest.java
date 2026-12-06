package com.example.helpdesk.platform.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.kafka.InjectKafkaCompanion;
import io.quarkus.test.kafka.KafkaCompanionResource;
import io.smallrye.common.annotation.Identifier;
import io.smallrye.reactive.messaging.kafka.companion.ConsumerTask;
import io.smallrye.reactive.messaging.kafka.companion.KafkaCompanion;
import jakarta.inject.Inject;
import java.io.UncheckedIOException;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.junit.jupiter.api.Test;

/**
 * The relay publishes what a module wrote to its outbox, in the order it was
 * written, with the key it was written with (Chapter 16).
 */
@QuarkusTest
@QuarkusTestResource(KafkaCompanionResource.class)
class OutboxRelayTest {

    @InjectKafkaCompanion
    KafkaCompanion kafka;

    @Inject
    @Identifier("tickets")
    Outbox outbox;

    @Inject
    ObjectMapper json;

    @Test
    void the_relay_publishes_every_entry_in_the_order_it_was_written() {
        var key = UUID.randomUUID().toString();
        var events = new OutgoingEvents(json);
        var now = Instant.now();
        // A type that no reader knows: every consumer of the topic ignores it.
        QuarkusTransaction.requiringNew().run(() -> {
            for (var sequence = 1; sequence <= 5; sequence++) {
                outbox.add(events.entry("helpdesk.tickets", key, "OrderCheck", 1, now, Map.of("sequence", sequence)));
            }
        });

        var records = kafka.consumeStrings().fromTopics("helpdesk.tickets");
        try {
            await().atMost(Duration.ofSeconds(20))
                    .untilAsserted(() -> assertThat(sequences(records, key)).containsExactly(1, 2, 3, 4, 5));
        } finally {
            records.stop();
        }
    }

    private List<Integer> sequences(ConsumerTask<String, String> records, String key) {
        return records.getRecords().stream()
                .filter(record -> key.equals(record.key()))
                .map(record -> {
                    try {
                        return json.readTree(record.value()).path("sequence").asInt();
                    } catch (JsonProcessingException e) {
                        throw new UncheckedIOException(e);
                    }
                })
                .toList();
    }
}
