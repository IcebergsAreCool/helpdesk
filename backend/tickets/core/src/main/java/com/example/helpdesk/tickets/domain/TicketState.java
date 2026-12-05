package com.example.helpdesk.tickets.domain;

public sealed interface TicketState
        permits New, Assigned, WaitingForCustomer, Resolved, Closed {
}
