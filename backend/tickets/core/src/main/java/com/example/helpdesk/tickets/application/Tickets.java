package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.tickets.domain.Ticket;
import com.example.helpdesk.tickets.domain.TicketNumber;
import java.util.Optional;

/** Loads and saves whole tickets, and hands out new identities. */
public interface Tickets {
    TicketId nextId();
    TicketNumber nextNumber();
    Optional<Ticket> byNumber(TicketNumber number);
    Optional<Ticket> byId(TicketId id);
    void add(Ticket ticket);
    long update(Ticket ticket);   // returns the new version; may throw ConcurrentChange
}
