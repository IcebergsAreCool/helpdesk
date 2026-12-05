package com.example.helpdesk.teams.application;

import com.example.helpdesk.teams.domain.TeamEvent;
import java.util.ArrayList;
import java.util.List;

public final class RecordingTeamEvents implements TeamEvents {

    private final List<TeamEvent> published = new ArrayList<>();

    @Override
    public void publish(List<TeamEvent> events) {
        published.addAll(events);
    }

    public List<TeamEvent> published() {
        return List.copyOf(published);
    }
}
