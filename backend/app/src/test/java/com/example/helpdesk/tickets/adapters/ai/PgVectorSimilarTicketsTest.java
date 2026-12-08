package com.example.helpdesk.tickets.adapters.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.tickets.adapters.testing.FakeEmbeddingModel;
import com.example.helpdesk.tickets.application.SimilarTickets.SolvedTicket;
import com.example.helpdesk.tickets.domain.Description;
import com.example.helpdesk.tickets.domain.TicketTitle;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.composite.CompositeMeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * A model that gives no answer is never an error: the search finds nothing,
 * and the embedding stays missing for {@link MissingEmbeddings} (Chapter 19).
 */
@QuarkusTest
class PgVectorSimilarTicketsTest {

    @Inject
    PgVectorSimilarTickets similarTickets;

    @Inject
    FakeEmbeddingModel model;

    @Inject
    MeterRegistry registry;

    /** Tests export no metrics, so this one counts for the test. */
    private final SimpleMeterRegistry counted = new SimpleMeterRegistry();

    @BeforeEach
    void count() {
        ((CompositeMeterRegistry) registry).add(counted);
    }

    @AfterEach
    void answerAgain() {
        model.answer();
        ((CompositeMeterRegistry) registry).remove(counted);
    }

    @Test
    void without_an_answer_the_search_finds_nothing() {
        model.fail(new IllegalStateException("The AI gateway is down"));

        var similar = similarTickets.similarTo(new TicketTitle("VPN is down"), new Description("Nobody can connect."), 6);

        assertThat(similar).isEmpty();
        assertThat(failures("similar-tickets")).isEqualTo(1);
    }

    @Test
    void without_an_answer_the_embedding_stays_missing() {
        model.fail(new IllegalStateException("The AI gateway is down"));
        var solved = new SolvedTicket(new TicketId(UUID.randomUUID()), new TicketTitle("VPN is down"),
                new Description("Nobody can connect."), "Restarted the VPN gateway.");

        assertThat(similarTickets.remember(solved)).isFalse();
        assertThat(failures("embeddings")).isEqualTo(1);
    }

    private double failures(String feature) {
        var counter = counted.find("helpdesk.ai.failures").tag("feature", feature).counter();
        return counter == null ? 0 : counter.count();
    }
}
