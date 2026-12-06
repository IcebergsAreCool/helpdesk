package com.example.helpdesk.teams.adapters.persistence;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.teams.application.Assignments;
import com.example.helpdesk.teams.domain.Assignment;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

@ApplicationScoped
class JpaAssignments implements Assignments {

    @Override
    public Optional<Assignment> byTicket(TicketId ticket) {
        return AssignmentEntity.<AssignmentEntity>findByIdOptional(ticket.value()).map(e -> new Assignment(
                new TicketId(e.ticketId), new CustomerId(e.customerId), e.category, new TeamId(e.teamId),
                new AgentId(e.agentId), e.open));
    }

    @Override
    public void save(Assignment assignment) {
        AssignmentEntity entity = AssignmentEntity.findById(assignment.ticket().value());
        if (entity == null) {
            entity = new AssignmentEntity();
            entity.ticketId = assignment.ticket().value();
        }
        entity.customerId = assignment.customer().value();
        entity.category = assignment.category();
        entity.teamId = assignment.team().value();
        entity.agentId = assignment.agent().value();
        entity.open = assignment.open();
        // Only now: Hibernate inserts the state the entity has when it is persisted.
        if (!entity.isPersistent()) {
            entity.persist();
        }
    }

    @Override
    public Map<AgentId, Long> openTicketsPerAgent() {
        var result = new HashMap<AgentId, Long>();
        AssignmentEntity.getEntityManager()
                .createQuery("select a.agentId, count(a) from AssignmentEntity a where a.open = true group by a.agentId",
                        Object[].class)
                .getResultList()
                .forEach(row -> result.put(new AgentId((String) row[0]), (Long) row[1]));
        return result;
    }
}
