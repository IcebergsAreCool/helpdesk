package com.example.helpdesk.tickets.adapters.rest;

import com.example.helpdesk.platform.rest.Problems;
import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketState;
import com.example.helpdesk.tickets.domain.TicketStatus;
import jakarta.ws.rs.core.Response;
import java.time.Instant;
import java.util.Locale;
import java.util.Map;

/** The Tickets module's problems, built with the platform's {@link Problems}. */
public final class TicketProblems {

    private TicketProblems() {}

    public static Response notFound(TicketNumber number) {
        return notFound(number.value());
    }

    static Response notFound(String number) {
        return Problems.notFound("ticket-not-found", "There is no ticket " + number + " that you may see.");
    }

    public static Response notOpen(TicketNumber number, TicketState state) {
        return Problems.conflict("ticket-not-open", "The ticket is not open",
                "Ticket " + number.value() + " is " + TicketStatus.of(state).name().toLowerCase(Locale.ROOT).replace('_', ' ') + ".",
                Map.of("state", TicketStatus.of(state).name()));
    }

    public static Response notResolved(TicketNumber number, TicketState state) {
        return Problems.conflict("ticket-not-resolved", "The ticket is not resolved",
                "Only a resolved ticket can be reopened.", Map.of("state", TicketStatus.of(state).name()));
    }

    public static Response reopenPeriodExpired(TicketNumber number, Instant deadline) {
        return Problems.conflict("reopen-period-expired", "The ticket can no longer be reopened",
                "Ticket " + number.value() + " could be reopened until " + deadline + ". Please open a new ticket.",
                Map.of("deadline", deadline.toString()));
    }

    public static Response attachmentLimitReached(TicketNumber number, int limit) {
        return Problems.conflict("attachment-limit-reached", "The ticket has all the files it can have",
                "Ticket " + number.value() + " already has " + limit + " files.", Map.of("limit", limit));
    }

    public static Response noSuggestion(TicketNumber number) {
        return Problems.conflict("no-suggestion", "There is no suggestion to review",
                "Ticket " + number.value() + " has no suggestion, or it was reviewed already.", Map.of());
    }

    public static Response changedInTheMeantime(TicketNumber number) {
        return Problems.changedInTheMeantime("Ticket " + number.value() + " was changed in the meantime. "
                + "Load it again, and repeat your change.");
    }
}
