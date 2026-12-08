package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.TicketId;

/** Stores the embedding of a resolved ticket, for the search for similar tickets. Started by TicketResolved. */
public interface RememberSolvedTicket {
    /** False if the embedding model gave no answer: the embedding is still missing, and may be tried again later. */
    boolean remember(TicketId ticket);
}
