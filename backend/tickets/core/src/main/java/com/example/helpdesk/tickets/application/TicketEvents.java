package com.example.helpdesk.tickets.application;

import com.example.helpdesk.tickets.domain.TicketEvent;
import java.util.List;

/** Publishes the module's domain events, in the transaction of the change that caused them. */
public interface TicketEvents {
    void publish(List<TicketEvent> events);
}
