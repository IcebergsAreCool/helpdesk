package com.example.helpdesk.servicelevels.adapters.messaging;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

import com.example.helpdesk.servicelevels.adapters.testing.TestClocks;
import com.example.helpdesk.servicelevels.adapters.testing.TestEvents;
import io.quarkus.test.common.QuarkusTestResource;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.kafka.InjectKafkaCompanion;
import io.quarkus.test.kafka.KafkaCompanionResource;
import io.smallrye.reactive.messaging.kafka.companion.KafkaCompanion;
import jakarta.inject.Inject;
import java.time.Duration;
import java.util.UUID;
import org.apache.kafka.clients.producer.ProducerRecord;
import org.junit.jupiter.api.Test;

@QuarkusTest
@QuarkusTestResource(KafkaCompanionResource.class)
class TicketEventsConsumerTest {

    @InjectKafkaCompanion
    KafkaCompanion kafka;

    @Inject
    TestClocks clocks;

    @Test
    void the_same_event_twice_starts_one_clock() {
        var ticketId = UUID.randomUUID().toString();
        var event = TestEvents.ticketCreated(ticketId, "acme", "2026-11-02T09:00:00Z");

        kafka.produceStrings()
                .fromRecords(new ProducerRecord<>("helpdesk.tickets", ticketId, event),
                             new ProducerRecord<>("helpdesk.tickets", ticketId, event))
                .awaitCompletion();

        await().atMost(Duration.ofSeconds(10))
                .untilAsserted(() -> assertThat(clocks.countFor(ticketId)).isEqualTo(1));
    }

    @Test
    void an_unreadable_event_ends_in_the_dead_letter_topic() {
        var key = UUID.randomUUID().toString();
        kafka.produceStrings()
                .fromRecords(new ProducerRecord<>("helpdesk.tickets", key, "{\"this is\": \"no event\"}"))
                .awaitCompletion();

        var deadLetters = kafka.consumeStrings()
                .fromTopics("helpdesk.service-levels.dead-letters")
                .awaitNextRecords(1, Duration.ofSeconds(20));

        assertThat(deadLetters.getRecords()).anySatisfy(record -> assertThat(record.key()).isEqualTo(key));
    }
}
