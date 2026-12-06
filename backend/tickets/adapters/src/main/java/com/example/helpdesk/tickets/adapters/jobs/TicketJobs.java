package com.example.helpdesk.tickets.adapters.jobs;

import com.example.helpdesk.platform.observability.InModule;
import com.example.helpdesk.platform.rest.Idempotency;
import com.example.helpdesk.tickets.application.CloseResolvedTickets;
import io.micrometer.core.instrument.Gauge;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.narayana.jta.QuarkusTransaction;
import io.quarkus.scheduler.Scheduled;
import io.smallrye.common.annotation.Identifier;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import java.sql.Timestamp;
import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.atomic.AtomicLong;
import org.jboss.logging.Logger;

/** The Tickets module's scheduled work. Each job is a driving adapter, like a REST method. */
@ApplicationScoped
@InModule("tickets")
public class TicketJobs {

    private static final Logger LOG = Logger.getLogger(TicketJobs.class);

    private final CloseResolvedTickets closeResolvedTickets;
    private final Idempotency idempotency;
    private final EntityManager entityManager;
    private final Clock clock;
    private final AtomicLong oldestUnassigned = new AtomicLong();

    TicketJobs(CloseResolvedTickets closeResolvedTickets, @Identifier("tickets") Idempotency idempotency,
               @PersistenceUnit("tickets") EntityManager entityManager, Clock clock, MeterRegistry registry) {
        this.closeResolvedTickets = closeResolvedTickets;
        this.idempotency = idempotency;
        this.entityManager = entityManager;
        this.clock = clock;
        // With its unit, the gauge appears as helpdesk_tickets_unassigned_oldest_age_seconds (Chapter 21).
        Gauge.builder("helpdesk.tickets.unassigned.oldest.age", oldestUnassigned, AtomicLong::get)
                .baseUnit("seconds")
                .description("How long the oldest ticket without a team has waited")
                .register(registry);
    }

    /** Closes resolved tickets whose period for reopening has passed. */
    @Scheduled(identity = "tickets-close-resolved", cron = "${helpdesk.tickets.close-resolved.cron:0 5 * * * ?}",
               concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void closeResolvedTickets() {
        var closed = closeResolvedTickets.closeExpired();
        LOG.infof("Closed %d resolved tickets", closed);
    }

    /** Partners may retry for 24 hours; after that, the key is forgotten. */
    @Scheduled(identity = "tickets-idempotency-keys", cron = "${helpdesk.tickets.idempotency-keys.cron:0 50 * * * ?}")
    void forgetOldIdempotencyKeys() {
        var removed = QuarkusTransaction.requiringNew().call(idempotency::forgetOldKeys);
        LOG.debugf("Forgot %d idempotency keys", removed);
    }

    /** How long the oldest ticket has been waiting for a team, in seconds: the gauge behind an alert. */
    @Scheduled(identity = "tickets-unassigned-age", every = "30s", delayed = "10s",
               concurrentExecution = Scheduled.ConcurrentExecution.SKIP)
    void measureUnassigned() {
        var oldest = QuarkusTransaction.requiringNew().call(() -> (Timestamp) entityManager
                .createNativeQuery("select min(created_at) from tickets where state = 'NEW'", Timestamp.class)
                .getSingleResult());
        oldestUnassigned.set(oldest == null ? 0 : Duration.between(oldest.toInstant(), clock.instant()).toSeconds());
    }
}
