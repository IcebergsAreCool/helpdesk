package com.example.helpdesk.servicelevels.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.servicelevels.domain.Priority;
import java.time.Instant;

/** What the ticket events do to a running clock. Each method is one small use case. */
public interface ClockChanges {
    void pause(TicketId ticket, Instant at, Actor actor);
    void resume(TicketId ticket, Instant at, Actor actor);
    void respond(TicketId ticket, Instant at, Actor actor);
    void stop(TicketId ticket, Instant at, Actor actor);
    void reprioritize(TicketId ticket, Priority priority, Actor actor);
}
