package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;

public interface CreateTicket {
    CreateTicketOutcome create(CreateTicketCommand command, Actor actor);
}
