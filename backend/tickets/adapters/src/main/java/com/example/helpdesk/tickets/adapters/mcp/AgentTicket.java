package com.example.helpdesk.tickets.adapters.mcp;

import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.tickets.application.TicketSummary;
import com.example.helpdesk.tickets.application.TicketView;
import java.time.Instant;
import java.util.List;
import java.util.Locale;

/**
 * A ticket as an AI agent reads it: the fields it needs to answer a user,
 * not every timestamp of the API. Internal comments are never part of it for
 * a customer contact, because {@code GetTicket} leaves them out.
 */
public record AgentTicket(String number, String title, String status, String priority, String category,
                          String team, Instant createdAt, String description, String solution,
                          List<AgentComment> comments) {

    public record AgentComment(String author, String text, Instant writtenAt) {}

    /** One line of a list: no description and no comments. */
    public record AgentTicketSummary(String number, String title, String status, String priority, Instant createdAt) {

        static AgentTicketSummary from(TicketSummary summary) {
            return new AgentTicketSummary(summary.number().value(), summary.title(), summary.status().name(),
                    summary.priority().name(), summary.createdAt());
        }
    }

    static AgentTicket from(TicketView view) {
        return new AgentTicket(view.number().value(), view.title(), view.status().name(), view.priority().name(),
                view.category().name(), view.team().map(TeamId::value).orElse(null), view.createdAt(),
                view.description(), view.solution().orElse(null),
                view.comments().stream()
                        .map(c -> new AgentComment(c.authorKind().name().toLowerCase(Locale.ROOT), c.text().value(), c.writtenAt()))
                        .toList());
    }
}
