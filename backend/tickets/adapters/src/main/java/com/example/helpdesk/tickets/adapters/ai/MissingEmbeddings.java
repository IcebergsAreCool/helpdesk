package com.example.helpdesk.tickets.adapters.ai;

import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.platform.observability.InModule;
import com.example.helpdesk.tickets.application.RememberSolvedTicket;
import io.quarkus.scheduler.Scheduled;
import jakarta.enterprise.context.ApplicationScoped;

/**
 * Calculates embeddings that are missing: after a model change, after a
 * contact was erased, or when the model failed when the ticket was solved.
 * A few at a time, so the gateway is never flooded.
 */
@ApplicationScoped
@InModule("tickets")
public class MissingEmbeddings {

    private static final int BATCH = 20;

    private final PgVectorSimilarTickets similarTickets;
    private final RememberSolvedTicket rememberSolvedTicket;

    MissingEmbeddings(PgVectorSimilarTickets similarTickets, RememberSolvedTicket rememberSolvedTicket) {
        this.similarTickets = similarTickets;
        this.rememberSolvedTicket = rememberSolvedTicket;
    }

    @Scheduled(identity = "tickets-missing-embeddings", every = "${helpdesk.tickets.missing-embeddings.every:5m}",
               delayed = "1m", concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void calculateMissing() {
        var missing = similarTickets.withoutEmbedding(BATCH);
        for (var id : missing) {
            if (!rememberSolvedTicket.remember(new TicketId(id))) {
                return;   // the model is not answering; the next run tries again
            }
        }
    }
}
