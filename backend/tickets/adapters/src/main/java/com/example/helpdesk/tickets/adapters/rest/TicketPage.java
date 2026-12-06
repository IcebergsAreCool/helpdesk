package com.example.helpdesk.tickets.adapters.rest;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.Page;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.tickets.application.TicketSummary;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

/** One page of a list. {@code next} is the cursor for the next page, or null on the last one. */
public record TicketPage(List<TicketListItem> items, Optional<String> next) {

    public record TicketListItem(String number, String title, String category, String priority, String status,
                                 String customer, Optional<String> team, Optional<String> agent, Instant createdAt,
                                 String serviceLevel) {

        static TicketListItem from(TicketSummary s) {
            return new TicketListItem(s.number().value(), s.title(), s.category().name(), s.priority().name(),
                    s.status().name(), s.customer().value(), s.team().map(TeamId::value),
                    s.agent().map(AgentId::value), s.createdAt(), s.serviceLevel().name());
        }
    }

    static TicketPage from(Page<TicketSummary> page) {
        return new TicketPage(page.items().stream().map(TicketListItem::from).toList(), page.next());
    }
}
