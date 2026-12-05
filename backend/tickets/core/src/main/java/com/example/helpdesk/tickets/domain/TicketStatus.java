package com.example.helpdesk.tickets.domain;

/** The name of a ticket's state, for lists, filters, and storage. */
public enum TicketStatus {
    NEW, ASSIGNED, WAITING_FOR_CUSTOMER, RESOLVED, CLOSED;

    public static TicketStatus of(TicketState state) {
        return switch (state) {
            case New _ -> NEW;
            case Assigned _ -> ASSIGNED;
            case WaitingForCustomer _ -> WAITING_FOR_CUSTOMER;
            case Resolved _ -> RESOLVED;
            case Closed _ -> CLOSED;
        };
    }
}
