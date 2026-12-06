package com.example.helpdesk.teams.adapters.persistence;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.teams.application.Escalations;
import com.example.helpdesk.teams.domain.Escalation;
import io.quarkus.panache.common.Page;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;

@ApplicationScoped
class JpaEscalations implements Escalations {

    @Override
    public void record(Escalation escalation) {
        var entity = new EscalationEntity();
        entity.ticketId = escalation.ticket().value();
        entity.teamId = escalation.team().value();
        entity.agentId = escalation.agent().value();
        entity.deadline = escalation.deadline();
        entity.missed = escalation.missed();
        entity.occurredAt = escalation.at();
        entity.persist();
    }

    @Override
    public List<Escalation> latestFor(TeamId team, int limit) {
        return EscalationEntity.<EscalationEntity>find("teamId", Sort.descending("occurredAt"), team.value())
                .page(Page.ofSize(limit))
                .list().stream()
                .map(e -> new Escalation(new TicketId(e.ticketId), new TeamId(e.teamId), new AgentId(e.agentId),
                        e.deadline, e.missed, e.occurredAt))
                .toList();
    }
}
