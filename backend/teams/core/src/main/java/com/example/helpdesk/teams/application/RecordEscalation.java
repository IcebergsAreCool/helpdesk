package com.example.helpdesk.teams.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.teams.domain.Escalation;
import java.time.Instant;
import java.util.List;

/** Remembers deadlines at risk or missed, for the team lead. Started by DeadlineAtRisk and DeadlineMissed. */
public interface RecordEscalation {

    void record(TicketId ticket, String deadline, boolean missed, Instant at, Actor actor);

    List<Escalation> latestFor(TeamId team, Actor actor);
}
