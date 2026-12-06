package com.example.helpdesk.teams.adapters.messaging;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.platform.messaging.OutboxEntry;
import com.example.helpdesk.platform.messaging.OutgoingEvents;
import com.example.helpdesk.teams.adapters.messaging.TeamMessages.TeamMembershipChangedV1;
import com.example.helpdesk.teams.adapters.messaging.TeamMessages.TicketAssignedV1;
import com.example.helpdesk.teams.domain.TeamEvent;
import com.example.helpdesk.teams.domain.TeamMembershipChanged;
import com.example.helpdesk.teams.domain.TicketAssigned;

public final class TeamEventMapper {

    public static final String TOPIC = "helpdesk.teams";

    private final OutgoingEvents events;

    public TeamEventMapper(OutgoingEvents events) {
        this.events = events;
    }

    public OutboxEntry toEntry(TeamEvent event) {
        return switch (event) {
            // the ticket's ID as key: the assignment stays in order with the ticket's other events
            case TicketAssigned e -> events.entry(TOPIC, e.ticket().value().toString(), "TicketAssigned", 1,
                    e.assignedAt(), new TicketAssignedV1(e.ticket().value(), e.team().value(), e.agent().value()));
            case TeamMembershipChanged e -> events.entry(TOPIC, e.team().value(), "TeamMembershipChanged", 1,
                    e.changedAt(), new TeamMembershipChangedV1(e.team().value(),
                            e.members().stream().map(AgentId::value).sorted().toList(),
                            e.customers().stream().map(CustomerId::value).sorted().toList()));
        };
    }
}
