package com.example.helpdesk.teams.application;

import com.example.helpdesk.teams.domain.TeamEvent;
import java.util.List;

public interface TeamEvents {
    void publish(List<TeamEvent> events);
}
