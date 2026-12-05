package com.example.helpdesk.tickets.application;

import com.example.helpdesk.tickets.domain.TicketNumber;

public record ReopenTicketCommand(TicketNumber number, String reason, long expectedVersion) {}
