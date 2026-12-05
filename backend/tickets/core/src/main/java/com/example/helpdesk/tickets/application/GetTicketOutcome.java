package com.example.helpdesk.tickets.application;

public sealed interface GetTicketOutcome {
    record Found(TicketView ticket) implements GetTicketOutcome {}
    record NotFound(String number) implements GetTicketOutcome {}
}
