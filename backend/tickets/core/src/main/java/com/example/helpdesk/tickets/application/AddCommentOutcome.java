package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Violation;
import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketState;
import java.util.List;

public sealed interface AddCommentOutcome {
    record Added(TicketNumber number, long version) implements AddCommentOutcome {}
    record NotFound(TicketNumber number) implements AddCommentOutcome {}
    record NotAllowed(String reason) implements AddCommentOutcome {}
    record NotOpen(TicketNumber number, TicketState state) implements AddCommentOutcome {}
    record Conflict(TicketNumber number) implements AddCommentOutcome {}
    record Rejected(List<Violation> violations) implements AddCommentOutcome {}
}
