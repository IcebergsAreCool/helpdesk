package com.example.helpdesk.tickets.adapters.persistence;

import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.tickets.application.ServiceLevelStatuses;
import com.example.helpdesk.tickets.domain.ServiceLevelStatus;
import jakarta.enterprise.context.ApplicationScoped;
import java.time.Instant;

@ApplicationScoped
class JpaServiceLevelStatuses implements ServiceLevelStatuses {

    @Override
    public ServiceLevelStatus of(TicketId ticket) {
        return ServiceLevelStatusEntity.<ServiceLevelStatusEntity>findByIdOptional(ticket.value())
                .map(entity -> ServiceLevelStatus.valueOf(entity.status))
                .orElse(ServiceLevelStatus.ON_TRACK);
    }

    @Override
    public void record(TicketId ticket, ServiceLevelStatus status, Instant at) {
        ServiceLevelStatusEntity entity = ServiceLevelStatusEntity.findById(ticket.value());
        if (entity == null) {
            entity = new ServiceLevelStatusEntity();
            entity.ticketId = ticket.value();
        }
        entity.status = status.name();
        entity.changedAt = at;
        // Only now: Hibernate inserts the state the entity has when it is persisted.
        if (!entity.isPersistent()) {
            entity.persist();
        }
    }
}
