package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.tickets.domain.TicketNumber;

public interface FindSimilarTickets {
    FindSimilarTicketsOutcome find(TicketNumber number, Actor actor);
}
