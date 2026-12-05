package com.example.helpdesk.teams.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.teams.domain.Escalation;
import java.time.Instant;
import java.util.List;

public final class RecordEscalationService implements RecordEscalation {

    private final Assignments assignments;
    private final Escalations escalations;
    private final UnitOfWork unitOfWork;

    public RecordEscalationService(Assignments assignments, Escalations escalations, UnitOfWork unitOfWork) {
        this.assignments = assignments;
        this.escalations = escalations;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public void record(TicketId ticket, String deadline, boolean missed, Instant at, Actor actor) {
        unitOfWork.inTransaction(() -> {
            assignments.byTicket(ticket).ifPresent(assignment -> escalations.record(
                    new Escalation(ticket, assignment.team(), assignment.agent(), deadline, missed, at)));
            return null;
        });
    }

    @Override
    public List<Escalation> latestFor(TeamId team, Actor actor) {
        if (!actor.isStaff() || !actor.teams().contains(team)) {
            return List.of();
        }
        return unitOfWork.inTransaction(() -> escalations.latestFor(team, 50));
    }
}
