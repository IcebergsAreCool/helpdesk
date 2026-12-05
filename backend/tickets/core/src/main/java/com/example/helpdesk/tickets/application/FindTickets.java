package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.Page;
import com.example.helpdesk.kernel.PageRequest;

public interface FindTickets {
    Page<TicketSummary> find(TicketFilter filter, PageRequest page, Actor actor);
}
