package com.example.helpdesk.tickets.adapters.persistence;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.ClientId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.tickets.application.AuditTrail;
import com.example.helpdesk.tickets.domain.TicketNumber;
import jakarta.enterprise.context.ApplicationScoped;
import java.sql.Timestamp;
import java.time.Clock;

/**
 * Writes one row per action into {@code audit_entries}, with the same entity
 * manager as the change it records: never a change without its entry.
 */
@ApplicationScoped
class JpaAuditTrail implements AuditTrail {

    private final Clock clock;

    JpaAuditTrail(Clock clock) {
        this.clock = clock;
    }

    @Override
    public void record(Actor actor, String action, TicketNumber ticket) {
        TicketEntity.getEntityManager().createNativeQuery("""
                        insert into audit_entries
                            (occurred_at, user_id, organization, channel, acting_client, action, ticket_number)
                        values (?1, ?2, ?3, ?4, ?5, ?6, ?7)""")
                .setParameter(1, Timestamp.from(clock.instant()))
                .setParameter(2, actor.user().value())
                .setParameter(3, actor.organization().map(CustomerId::value).orElse(null))
                .setParameter(4, actor.channel().name())
                .setParameter(5, actor.actingClient().map(ClientId::value).orElse(null))
                .setParameter(6, action)
                .setParameter(7, ticket.value())
                .executeUpdate();
    }
}
