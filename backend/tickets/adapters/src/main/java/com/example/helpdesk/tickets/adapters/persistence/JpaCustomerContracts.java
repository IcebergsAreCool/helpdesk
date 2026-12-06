package com.example.helpdesk.tickets.adapters.persistence;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.tickets.application.CustomerContracts;
import com.example.helpdesk.tickets.domain.ContractLevel;
import jakarta.enterprise.context.ApplicationScoped;
import java.sql.Timestamp;
import java.time.Instant;

/** The local copy of each customer's contract level, in the table {@code customer_contracts}. */
@ApplicationScoped
class JpaCustomerContracts implements CustomerContracts {

    @Override
    public ContractLevel levelOf(CustomerId customer) {
        var levels = TicketEntity.getEntityManager()
                .createNativeQuery("select level from customer_contracts where customer_id = ?1", String.class)
                .setParameter(1, customer.value())
                .getResultList();
        // a missing copy never grants more than the contract does
        return levels.isEmpty() ? ContractLevel.BASIC : ContractLevel.valueOf((String) levels.getFirst());
    }

    @Override
    public void record(CustomerId customer, ContractLevel level, Instant changedAt) {
        TicketEntity.getEntityManager().createNativeQuery("""
                        insert into customer_contracts (customer_id, level, changed_at)
                        values (?1, ?2, ?3)
                        on conflict (customer_id) do update
                           set level = excluded.level, changed_at = excluded.changed_at
                         where customer_contracts.changed_at < excluded.changed_at""")
                .setParameter(1, customer.value())
                .setParameter(2, level.name())
                .setParameter(3, Timestamp.from(changedAt))
                .executeUpdate();
    }
}
