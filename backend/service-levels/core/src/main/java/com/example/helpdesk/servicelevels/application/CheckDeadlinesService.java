package com.example.helpdesk.servicelevels.application;

import com.example.helpdesk.kernel.ConcurrentChange;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UnitOfWork;
import java.time.Clock;
import java.time.Instant;
import java.util.Optional;

public final class CheckDeadlinesService implements CheckDeadlines {

    private static final int BATCH = 200;

    private final Clocks clocks;
    private final ContractTermsCopies terms;
    private final ServiceLevelEvents events;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public CheckDeadlinesService(Clocks clocks, ContractTermsCopies terms, ServiceLevelEvents events,
                                 UnitOfWork unitOfWork, Clock clock) {
        this.clocks = clocks;
        this.terms = terms;
        this.events = events;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    @Override
    public int checkAll() {
        var now = clock.instant();
        var warnings = 0;
        Optional<TicketId> after = Optional.empty();
        while (true) {
            var cursor = after;
            var batch = unitOfWork.inTransaction(() -> clocks.running(BATCH, cursor));
            for (var ticket : batch) {
                try {
                    warnings += unitOfWork.inTransaction(() -> check(ticket, now));
                } catch (ConcurrentChange change) {
                    // an event changed the clock meanwhile; the next run checks it again
                }
            }
            if (batch.size() < BATCH) {
                return warnings;
            }
            after = Optional.of(batch.getLast());
        }
    }

    private int check(TicketId ticket, Instant now) {
        var found = clocks.byTicket(ticket);
        if (found.isEmpty()) {
            return 0;
        }
        var serviceClock = found.get();
        // A clock whose contract has not arrived yet waits; it counts from the creation time once it does.
        var contract = terms.termsOf(serviceClock.customer());
        if (contract.isEmpty()) {
            return 0;
        }
        serviceClock.check(now, contract.get());
        var newEvents = serviceClock.pullEvents();
        if (!newEvents.isEmpty()) {
            clocks.update(serviceClock);
            events.publish(newEvents);
        }
        return newEvents.size();
    }
}
