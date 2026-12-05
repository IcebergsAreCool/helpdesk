package com.example.helpdesk.tickets.domain;

public final class TicketNotAssigned extends TicketRuleBroken {

    public TicketNotAssigned(TicketNumber number) {
        super(number, "Ticket " + number + " is not assigned to a team yet.");
    }
}
