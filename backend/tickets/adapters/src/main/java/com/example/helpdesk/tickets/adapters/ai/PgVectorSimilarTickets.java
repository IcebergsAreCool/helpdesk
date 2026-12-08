package com.example.helpdesk.tickets.adapters.ai;

import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.platform.observability.ErrorCodes;
import com.example.helpdesk.tickets.application.SimilarTickets;
import com.example.helpdesk.tickets.domain.Description;
import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketTitle;
import dev.langchain4j.model.embedding.EmbeddingModel;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import java.time.temporal.ChronoUnit;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.faulttolerance.Fallback;
import org.eclipse.microprofile.faulttolerance.Timeout;
import org.jboss.logging.Logger;

/**
 * Embeddings of solved tickets in pgvector, in the module's own schema. The
 * model is always called outside a transaction; only the short write or
 * read runs in one. A model that gives no answer is never an error: the
 * embedding stays missing for {@link MissingEmbeddings}, and the search finds
 * nothing (Chapter 19).
 */
@ApplicationScoped
class PgVectorSimilarTickets implements SimilarTickets {

    private static final Logger LOG = Logger.getLogger(PgVectorSimilarTickets.class);

    private final EmbeddingModel embeddings;
    private final EntityManager entityManager;
    private final String model;
    private final MeterRegistry registry;

    PgVectorSimilarTickets(EmbeddingModel embeddings, @PersistenceUnit("tickets") EntityManager entityManager,
                           @ConfigProperty(name = "quarkus.langchain4j.openai.embedding-model.model-name") String model,
                           MeterRegistry registry) {
        this.embeddings = embeddings;
        this.entityManager = entityManager;
        this.model = model;
        this.registry = registry;
    }

    /** The name of the model whose embeddings the search uses. */
    String model() {
        return model;
    }

    @Override
    public boolean remember(SolvedTicket ticket) {
        String vector;
        try {
            vector = embed(ticket.title().value() + "\n" + ticket.description().value() + "\n" + ticket.solution());
        } catch (RuntimeException e) {
            modelFailed("embeddings", e);
            return false;
        }
        // an insert that replaces an earlier row for the same ticket: idempotent by nature
        QuarkusTransaction.requiringNew().run(() -> entityManager.createNativeQuery("""
                        insert into ticket_embeddings (ticket_id, model, embedding)
                        values (?1, ?2, cast(?3 as vector))
                        on conflict (ticket_id) do update
                           set model = excluded.model, embedding = excluded.embedding""")
                .setParameter(1, ticket.id().value())
                .setParameter(2, model)
                .setParameter(3, vector)
                .executeUpdate());
        return true;
    }

    @Override
    @Timeout(value = 5, unit = ChronoUnit.SECONDS)
    @Fallback(fallbackMethod = "noneFound", skipOn = PersistenceException.class)   // the database's failures stay errors
    @SuppressWarnings("unchecked")
    public List<SimilarTicket> similarTo(TicketTitle title, Description description, int limit) {
        var vector = embed(title.value() + "\n" + description.value());
        List<Object[]> rows = QuarkusTransaction.requiringNew().call(() -> entityManager.createNativeQuery("""
                        select t.number, t.title, t.solution
                          from ticket_embeddings e
                          join tickets t on t.id = e.ticket_id
                         where e.model = ?1
                           and t.solution is not null
                         order by e.embedding <=> cast(?2 as vector)
                         limit ?3""")
                .setParameter(1, model)
                .setParameter(2, vector)
                .setParameter(3, limit)
                .getResultList());
        return rows.stream()
                .map(row -> new SimilarTicket(new TicketNumber((String) row[0]), (String) row[1], (String) row[2]))
                .toList();
    }

    /** An agent waits for the search: a slow or failing model means no similar tickets, not an error. */
    List<SimilarTicket> noneFound(TicketTitle title, Description description, int limit, Throwable failure) {
        modelFailed("similar-tickets", failure);
        return List.of();
    }

    @Override
    public void forget(Collection<TicketId> tickets) {
        if (tickets.isEmpty()) {
            return;
        }
        // runs in the caller's transaction, together with erasing the contact
        entityManager.createNativeQuery("delete from ticket_embeddings where ticket_id in (:tickets)")
                .setParameter("tickets", tickets.stream().map(TicketId::value).toList())
                .executeUpdate();
    }

    /** IDs of solved tickets without an embedding of the current model, for {@link MissingEmbeddings}. */
    @SuppressWarnings("unchecked")
    List<UUID> withoutEmbedding(int limit) {
        return QuarkusTransaction.requiringNew().call(() -> entityManager.createNativeQuery("""
                        select t.id from tickets t
                         where t.state in ('RESOLVED', 'CLOSED')
                           and not exists (select 1 from ticket_embeddings e
                                            where e.ticket_id = t.id and e.model = ?1)
                         order by t.resolved_at desc nulls last
                         limit ?2""", UUID.class)
                .setParameter(1, model)
                .setParameter(2, limit)
                .getResultList());
    }

    private String embed(String text) {
        var vector = embeddings.embed(text).content().vector();
        var builder = new StringBuilder("[");
        for (var i = 0; i < vector.length; i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(vector[i]);
        }
        return builder.append(']').toString();
    }

    private void modelFailed(String feature, Throwable failure) {
        // never the text: it contains the customer's words
        ErrorCodes.warn(LOG, ErrorCodes.MODEL_FAILED, null, "The embedding model gave no answer: %s",
                failure.getClass().getSimpleName());
        registry.counter("helpdesk.ai.failures", "feature", feature).increment();
    }
}
