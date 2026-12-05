package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.tickets.domain.ServiceLevelStatus;
import java.time.Instant;

public final class RecordServiceLevelWarningService implements RecordServiceLevelWarning {

    private final ServiceLevelStatuses statuses;
    private final UnitOfWork unitOfWork;

    public RecordServiceLevelWarningService(ServiceLevelStatuses statuses, UnitOfWork unitOfWork) {
        this.statuses = statuses;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public void record(TicketId ticket, ServiceLevelStatus status, Instant at, Actor actor) {
        unitOfWork.inTransaction(() -> {
            statuses.record(ticket, statuses.of(ticket).worst(status), at);
            return null;
        });
    }
}
