package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;

public interface ReopenTicket {
    ReopenTicketOutcome reopen(ReopenTicketCommand command, Actor actor);
}
