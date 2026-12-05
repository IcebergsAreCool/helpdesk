package com.example.helpdesk.tickets.domain;

import java.time.Instant;

public final class ReopenPeriodExpired extends TicketRuleBroken {

    private final Instant deadline;

    public ReopenPeriodExpired(TicketNumber number, Instant deadline) {
        super(number, "Ticket " + number + " could only be reopened until " + deadline + ".");
        this.deadline = deadline;
    }

    public Instant deadline() { return deadline; }
}
