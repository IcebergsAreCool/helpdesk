package com.example.helpdesk.tickets.domain;

public final class TicketNotResolved extends TicketRuleBroken {

    private final transient TicketState state;

    public TicketNotResolved(TicketNumber number, TicketState state) {
        super(number, "Ticket " + number + " is not resolved.");
        this.state = state;
    }

    public TicketState state() { return state; }
}
