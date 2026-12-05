package com.example.helpdesk.tickets.domain;

public final class TicketNotOpen extends TicketRuleBroken {

    private final transient TicketState state;

    public TicketNotOpen(TicketNumber number, TicketState state) {
        super(number, "Ticket " + number + " is no longer open.");
        this.state = state;
    }

    public TicketState state() { return state; }
}
