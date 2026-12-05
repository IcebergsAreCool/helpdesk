package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;

public interface ResolveTicket {
    ResolveTicketOutcome resolve(ResolveTicketCommand command, Actor actor);
}
