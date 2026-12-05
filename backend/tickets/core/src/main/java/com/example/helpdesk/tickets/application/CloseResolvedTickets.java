package com.example.helpdesk.tickets.application;

/** Closes the resolved tickets whose period for reopening has passed. Run by a scheduled job. */
public interface CloseResolvedTickets {

    /** Returns the number of tickets closed in this run. */
    int closeExpired();
}
