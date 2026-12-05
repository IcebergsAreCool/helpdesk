package com.example.helpdesk.tickets.domain;

public final class AttachmentLimitReached extends TicketRuleBroken {

    private final int limit;

    public AttachmentLimitReached(TicketNumber number, int limit) {
        super(number, "Ticket " + number + " already has " + limit + " attachments.");
        this.limit = limit;
    }

    public int limit() { return limit; }
}
