package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.tickets.domain.Category;
import com.example.helpdesk.tickets.domain.Description;
import com.example.helpdesk.tickets.domain.TicketTitle;
import java.util.List;

/** Only the ticket's text and the lists to choose from: no customer, no contact, no contract. */
public record TriageRequest(TicketTitle title, Description description,
                            List<Category> categories, List<TeamId> teams) {
}
