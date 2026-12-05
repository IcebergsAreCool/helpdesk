package com.example.helpdesk.teams.domain;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TicketId;

/** What the Teams module knows about a ticket it must route: only what routing needs. */
public record TicketToRoute(TicketId ticket, CustomerId customer, String category) {
}
