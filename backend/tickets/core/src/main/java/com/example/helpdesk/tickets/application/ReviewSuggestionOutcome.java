package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Violation;
import com.example.helpdesk.tickets.domain.Review;
import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketState;
import java.util.List;

public sealed interface ReviewSuggestionOutcome {
    record Done(TicketNumber number, long version, Review review) implements ReviewSuggestionOutcome {}
    record NotFound(TicketNumber number) implements ReviewSuggestionOutcome {}
    record NotAllowed(String reason) implements ReviewSuggestionOutcome {}
    record NoSuggestion(TicketNumber number) implements ReviewSuggestionOutcome {}
    record NotOpen(TicketNumber number, TicketState state) implements ReviewSuggestionOutcome {}
    record Conflict(TicketNumber number) implements ReviewSuggestionOutcome {}
    record Rejected(List<Violation> violations) implements ReviewSuggestionOutcome {}
}
