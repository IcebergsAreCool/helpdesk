package com.example.helpdesk.tickets.application;

import com.example.helpdesk.tickets.domain.TicketNumber;

/** The version is the one the user saw when they wrote the solution. */
public record ResolveTicketCommand(TicketNumber number, String solution, long expectedVersion) {}
