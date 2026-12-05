package com.example.helpdesk.tickets.domain;

public final class SolutionRequired extends TicketRuleBroken {

    public SolutionRequired(TicketNumber number) {
        super(number, "Ticket " + number + " can only be resolved with a solution.");
    }
}
