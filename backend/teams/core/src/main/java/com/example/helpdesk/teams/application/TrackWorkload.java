package com.example.helpdesk.teams.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.TicketId;

/** Keeps every agent's number of open tickets right. Started by TicketResolved, TicketClosed, and TicketReopened. */
public interface TrackWorkload {
    void ticketDone(TicketId ticket, Actor actor);
    void ticketReopened(TicketId ticket, Actor actor);
}
