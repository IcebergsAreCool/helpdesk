package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.TicketId;

/** The domain events of the Tickets module. Each one is a record. */
public sealed interface TicketEvent
        permits TicketCreated, FirstResponseGiven, TicketWaitingForCustomer, CustomerReplied,
                TicketReclassified, TicketResolved, TicketReopened, TicketClosed {

    TicketId ticketId();
}
