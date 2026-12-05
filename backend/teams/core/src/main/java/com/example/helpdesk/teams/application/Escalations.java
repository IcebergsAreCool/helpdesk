package com.example.helpdesk.teams.application;

import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.teams.domain.Escalation;
import java.util.List;

public interface Escalations {
    void record(Escalation escalation);
    List<Escalation> latestFor(TeamId team, int limit);
}
