package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;

public interface GetTicket {

    /** The number arrives as text: an agent may send anything, and an invalid number is simply not found. */
    GetTicketOutcome get(String number, Actor actor);
}
