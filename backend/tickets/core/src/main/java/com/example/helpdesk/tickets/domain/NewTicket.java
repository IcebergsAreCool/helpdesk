package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.UserId;

/** The already valid data of a ticket that is about to be opened. */
public record NewTicket(CustomerId customer, UserId reporter, TicketTitle title,
                        Description description, Category category, Priority priority) {
}
