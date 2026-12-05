package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.TicketId;

/** Asks the model for a triage suggestion for a new ticket. Started by TicketCreated. */
public interface SuggestTriage {
    void suggest(TicketId ticket, Actor actor);
}
