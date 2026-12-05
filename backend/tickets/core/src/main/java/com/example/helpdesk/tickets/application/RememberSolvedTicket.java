package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.TicketId;

/** Stores the embedding of a resolved ticket, for the search for similar tickets. Started by TicketResolved. */
public interface RememberSolvedTicket {
    void remember(TicketId ticket);
}
