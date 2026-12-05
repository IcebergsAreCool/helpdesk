package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UnitOfWork;
import java.util.Optional;

public final class RecordAssignmentService implements RecordAssignment {

    private final Tickets tickets;
    private final AuditTrail audit;
    private final UnitOfWork unitOfWork;

    public RecordAssignmentService(Tickets tickets, AuditTrail audit, UnitOfWork unitOfWork) {
        this.tickets = tickets;
        this.audit = audit;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public void record(TicketId id, TeamId team, AgentId agent, Actor actor) {
        unitOfWork.inTransaction(() -> {
            var found = tickets.byId(id).filter(ticket -> ticket.isOpen());
            if (found.isEmpty()) {
                return null;   // resolved or closed in the meantime: nothing left to assign
            }
            var ticket = found.get();
            if (ticket.team().equals(Optional.of(team)) && ticket.agent().equals(Optional.of(agent))) {
                return null;   // the same event a second time
            }
            ticket.assign(team, agent);
            tickets.update(ticket);
            audit.record(actor, "ticket.assigned", ticket.number());
            return null;
        });
    }
}
