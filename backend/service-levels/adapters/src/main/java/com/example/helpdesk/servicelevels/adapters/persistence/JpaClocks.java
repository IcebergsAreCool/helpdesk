package com.example.helpdesk.servicelevels.adapters.persistence;

import com.example.helpdesk.kernel.ConcurrentChange;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.servicelevels.adapters.persistence.ClockEntity.PauseRow;
import com.example.helpdesk.servicelevels.application.Clocks;
import com.example.helpdesk.servicelevels.domain.ClockSnapshot;
import com.example.helpdesk.servicelevels.domain.ClockSnapshot.Warning;
import com.example.helpdesk.servicelevels.domain.Pause;
import com.example.helpdesk.servicelevels.domain.Priority;
import com.example.helpdesk.servicelevels.domain.ServiceLevelClock;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.OptimisticLockException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@ApplicationScoped
class JpaClocks implements Clocks {

    @Override
    public Optional<ServiceLevelClock> byTicket(TicketId ticket) {
        return ClockEntity.<ClockEntity>findByIdOptional(ticket.value()).map(JpaClocks::toDomain);
    }

    @Override
    public void add(ServiceLevelClock clock) {
        var entity = new ClockEntity();
        copy(clock.snapshot(), entity);
        entity.persist();
    }

    @Override
    public long update(ServiceLevelClock clock) {
        var snapshot = clock.snapshot();
        ClockEntity entity = ClockEntity.findById(snapshot.ticket().value());
        if (entity.version != snapshot.version()) {
            throw new ConcurrentChange();
        }
        copy(snapshot, entity);
        try {
            ClockEntity.flush();
        } catch (OptimisticLockException e) {
            throw new ConcurrentChange();
        }
        return entity.version;
    }

    @Override
    public List<TicketId> running(int limit, Optional<TicketId> after) {
        var query = after.isPresent()
                ? ClockEntity.getEntityManager().createQuery(
                        "select c.ticketId from ClockEntity c where c.stoppedAt is null and c.ticketId > :after "
                                + "order by c.ticketId", UUID.class).setParameter("after", after.get().value())
                : ClockEntity.getEntityManager().createQuery(
                        "select c.ticketId from ClockEntity c where c.stoppedAt is null order by c.ticketId", UUID.class);
        return query.setMaxResults(limit).getResultList().stream().map(TicketId::new).toList();
    }

    private static void copy(ClockSnapshot s, ClockEntity e) {
        e.ticketId = s.ticket().value();
        e.customerId = s.customer().value();
        e.priority = s.priority().name();
        e.startedAt = s.startedAt();
        e.pauses = s.pauses().stream().map(p -> new PauseRow(p.from(), p.until().orElse(null)))
                .collect(Collectors.toCollection(ArrayList::new));
        e.respondedAt = s.respondedAt().orElse(null);
        e.stoppedAt = s.stoppedAt().orElse(null);
        e.reported = s.reported().stream().map(Enum::name).sorted().collect(Collectors.toCollection(ArrayList::new));
    }

    private static ServiceLevelClock toDomain(ClockEntity e) {
        return ServiceLevelClock.restore(new ClockSnapshot(new TicketId(e.ticketId), new CustomerId(e.customerId),
                Priority.valueOf(e.priority), e.startedAt,
                e.pauses.stream().map(p -> new Pause(p.from(), Optional.ofNullable(p.until()))).toList(),
                Optional.ofNullable(e.respondedAt), Optional.ofNullable(e.stoppedAt),
                e.reported.stream().map(Warning::valueOf).collect(Collectors.toSet()), e.version));
    }
}
