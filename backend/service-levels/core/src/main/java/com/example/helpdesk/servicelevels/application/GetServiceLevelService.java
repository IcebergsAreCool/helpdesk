package com.example.helpdesk.servicelevels.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.Permission;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UnitOfWork;
import java.time.Clock;
import java.time.Duration;
import java.util.Optional;

public final class GetServiceLevelService implements GetServiceLevel {

    private final Clocks clocks;
    private final ContractTermsCopies terms;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public GetServiceLevelService(Clocks clocks, ContractTermsCopies terms, UnitOfWork unitOfWork, Clock clock) {
        this.clocks = clocks;
        this.terms = terms;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    @Override
    public Optional<ServiceLevelView> get(TicketId ticket, Actor actor) {
        if (!actor.may(Permission.READ_TICKETS)) {
            return Optional.empty();
        }
        return unitOfWork.inTransaction(() -> clocks.byTicket(ticket)
                .filter(found -> actor.organization().map(found.customer()::equals).orElse(true))
                .map(found -> {
                    var contract = terms.termsOf(found.customer());
                    var used = contract.map(c -> found.elapsed(clock.instant(), c.calendar())).orElse(Duration.ZERO);
                    var targets = contract.map(c -> c.targetsFor(found.priority()));
                    return new ServiceLevelView(found.priority().name(), found.isRunning(), found.isPaused(), used,
                            targets.map(t -> t.response()), targets.map(t -> t.resolution()),
                            found.respondedAt().isPresent());
                }));
    }
}
