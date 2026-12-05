package com.example.helpdesk.servicelevels.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.servicelevels.domain.Priority;
import com.example.helpdesk.servicelevels.domain.ServiceLevelClock;
import java.time.Instant;
import java.util.function.Consumer;

/**
 * Starts and changes clocks. The consumers call these methods inside their own
 * transaction, together with the record of the processed event; the unit of
 * work joins it.
 */
public final class ClockService implements StartClock, ClockChanges {

    private final Clocks clocks;
    private final UnitOfWork unitOfWork;

    public ClockService(Clocks clocks, UnitOfWork unitOfWork) {
        this.clocks = clocks;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public void start(StartClockCommand command, Actor actor) {
        unitOfWork.inTransaction(() -> {
            if (clocks.byTicket(command.ticket()).isEmpty()) {
                clocks.add(ServiceLevelClock.start(command.ticket(), command.customer(), command.priority(),
                        command.createdAt()));
            }
            return null;
        });
    }

    @Override
    public void pause(TicketId ticket, Instant at, Actor actor) {
        change(ticket, clock -> clock.pause(at));
    }

    @Override
    public void resume(TicketId ticket, Instant at, Actor actor) {
        change(ticket, clock -> clock.resume(at));
    }

    @Override
    public void respond(TicketId ticket, Instant at, Actor actor) {
        change(ticket, clock -> clock.respond(at));
    }

    @Override
    public void stop(TicketId ticket, Instant at, Actor actor) {
        change(ticket, clock -> clock.stop(at));
    }

    @Override
    public void reprioritize(TicketId ticket, Priority priority, Actor actor) {
        change(ticket, clock -> clock.reprioritize(priority));
    }

    private void change(TicketId ticket, Consumer<ServiceLevelClock> change) {
        unitOfWork.inTransaction(() -> {
            // Events of one ticket arrive in order, so the clock exists; if not, the ticket
            // was created before this module started listening, and there is nothing to measure.
            clocks.byTicket(ticket).ifPresent(clock -> {
                change.accept(clock);
                clocks.update(clock);
            });
            return null;
        });
    }
}
