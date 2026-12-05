package com.example.helpdesk.tickets.domain;

/** A rule of the ticket that a change would break. The use case turns it into an outcome. */
public abstract sealed class TicketRuleBroken extends RuntimeException
        permits TicketNotOpen, TicketNotAssigned, TicketNotResolved,
                SolutionRequired, ReopenPeriodExpired, AttachmentLimitReached {

    private final TicketNumber number;

    protected TicketRuleBroken(TicketNumber number, String message) {
        super(message);
        this.number = number;
    }

    public TicketNumber number() { return number; }
}
