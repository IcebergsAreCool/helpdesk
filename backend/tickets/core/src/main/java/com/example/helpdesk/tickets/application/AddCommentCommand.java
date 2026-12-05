package com.example.helpdesk.tickets.application;

import com.example.helpdesk.tickets.domain.TicketNumber;

/**
 * A comment on a ticket. An agent may mark it as internal, and may ask the
 * customer for information: the ticket then waits for the customer's reply.
 */
public record AddCommentCommand(TicketNumber number, String text, boolean internal, boolean waitForCustomer) {}
