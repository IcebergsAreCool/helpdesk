package com.example.helpdesk.teams.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.teams.domain.AssignmentOutcome;
import com.example.helpdesk.teams.domain.TicketToRoute;
import java.time.Instant;

/** Chooses a team and an agent for a new ticket. Started by TicketCreated. */
public interface AssignTicket {
    AssignmentOutcome assign(TicketToRoute ticket, Instant createdAt, Actor actor);
}
