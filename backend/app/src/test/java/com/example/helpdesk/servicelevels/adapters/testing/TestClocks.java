package com.example.helpdesk.servicelevels.adapters.testing;

import io.quarkus.hibernate.orm.PersistenceUnit;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import java.util.UUID;

/** Looks into the Service levels module's clocks, for tests that wait for an event to arrive. */
@ApplicationScoped
public class TestClocks {

    private final EntityManager entityManager;

    TestClocks(@PersistenceUnit("service-levels") EntityManager entityManager) {
        this.entityManager = entityManager;
    }

    public long countFor(String ticketId) {
        return QuarkusTransaction.requiringNew().call(() -> ((Number) entityManager
                .createNativeQuery("select count(*) from clocks where ticket_id = ?1")
                .setParameter(1, UUID.fromString(ticketId))
                .getSingleResult()).longValue());
    }
}
