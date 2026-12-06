package com.example.helpdesk.tickets.adapters.ai;

import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.platform.observability.ErrorCodes;
import com.example.helpdesk.tickets.application.SimilarTickets;
import com.example.helpdesk.tickets.domain.Description;
import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketTitle;
import dev.langchain4j.model.embedding.EmbeddingModel;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.jboss.logging.Logger;

/**
 * Embeddings of solved tickets in pgvector, in the module's own schema. The
 * model is always called outside a transaction; only the short write or
 * read runs in one.
 */
@ApplicationScoped
class PgVectorSimilarTickets implements SimilarTickets {

    private static final Logger LOG = Logger.getLogger(PgVectorSimilarTickets.class);

    private final EmbeddingModel embeddings;
    private final EntityManager entityManager;
    private final String model;

    PgVectorSimilarTickets(EmbeddingModel embeddings, @PersistenceUnit("tickets") EntityManager entityManager,
                           @ConfigProperty(name = "quarkus.langchain4j.openai.embedding-model.model-name") String model) {
        this.embeddings = embeddings;
        this.entityManager = entityManager;
        this.model = model;
    }

    /** The name of the model whose embeddings the search uses. */
    String model() {
        return model;
    }

    @Override
    public void remember(SolvedTicket ticket) {
        var vector = embed(ticket.title().value() + "\n" + ticket.description().value() + "\n" + ticket.solution());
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
    }

    @Override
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
        try {
            var vector = embeddings.embed(text).content().vector();
            var builder = new StringBuilder("[");
            for (var i = 0; i < vector.length; i++) {
                if (i > 0) {
                    builder.append(',');
                }
                builder.append(vector[i]);
            }
            return builder.append(']').toString();
        } catch (RuntimeException e) {
            ErrorCodes.warn(LOG, ErrorCodes.MODEL_FAILED, null, "The embedding model gave no answer: %s",
                    e.getClass().getSimpleName());
            throw e;
        }
    }
}
