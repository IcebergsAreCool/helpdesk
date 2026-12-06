package com.example.helpdesk.teams.adapters.messaging;

import com.example.helpdesk.platform.messaging.Outbox;
import com.example.helpdesk.teams.application.TeamEvents;
import com.example.helpdesk.teams.domain.TeamEvent;
import java.util.List;

public final class OutboxTeamEvents implements TeamEvents {

    private final Outbox outbox;
    private final TeamEventMapper mapper;

    public OutboxTeamEvents(Outbox outbox, TeamEventMapper mapper) {
        this.outbox = outbox;
        this.mapper = mapper;
    }

    @Override
    public void publish(List<TeamEvent> events) {
        events.stream().map(mapper::toEntry).forEach(outbox::add);
    }
}
