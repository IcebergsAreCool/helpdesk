package com.example.helpdesk.tickets.adapters.persistence;

import com.example.helpdesk.kernel.ConcurrentChange;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.tickets.application.Tickets;
import com.example.helpdesk.tickets.domain.Ticket;
import com.example.helpdesk.tickets.domain.TicketNumber;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.LockModeType;
import jakarta.persistence.OptimisticLockException;
import java.util.Optional;
import java.util.UUID;

@ApplicationScoped
class JpaTickets implements Tickets {

    @Override
    public TicketId nextId() {
        return new TicketId(UUID.randomUUID());
    }

    @Override
    public TicketNumber nextNumber() {
        var next = (Long) TicketEntity.getEntityManager()
                .createNativeQuery("select nextval('ticket_numbers')", Long.class)
                .getSingleResult();
        return new TicketNumber("HD-%06d".formatted(next));
    }

    @Override
    public Optional<Ticket> byNumber(TicketNumber number) {
        return TicketEntity.<TicketEntity>find("number", number.value())
                .firstResultOptional()
                .map(TicketMapper::toDomain);
    }

    @Override
    public Optional<Ticket> byId(TicketId id) {
        return TicketEntity.<TicketEntity>findByIdOptional(id.value())
                .map(TicketMapper::toDomain);
    }

    @Override
    public void add(Ticket ticket) {
        var entity = new TicketEntity();
        TicketMapper.copy(ticket.snapshot(), entity);
        entity.persist();
    }

    @Override
    public long update(Ticket ticket) {
        var snapshot = ticket.snapshot();
        TicketEntity entity = TicketEntity.findById(snapshot.id().value());
        if (entity.version != snapshot.version()) {
            throw new ConcurrentChange();
        }
        TicketMapper.copy(snapshot, entity);
        try {
            TicketEntity.flush();
            if (entity.version == snapshot.version()) {
                // Only comments or attachments were added. Hibernate does not count a change
                // to a mappedBy collection as a change of the ticket, but the ETag must change.
                TicketEntity.getEntityManager().lock(entity, LockModeType.PESSIMISTIC_FORCE_INCREMENT);
            }
        } catch (OptimisticLockException e) {
            throw new ConcurrentChange();
        }
        return entity.version;
    }
}
