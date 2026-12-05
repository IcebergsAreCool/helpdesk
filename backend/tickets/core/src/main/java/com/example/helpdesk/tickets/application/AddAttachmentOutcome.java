package com.example.helpdesk.tickets.application;

import com.example.helpdesk.tickets.domain.TicketNumber;
import com.example.helpdesk.tickets.domain.TicketState;

public sealed interface AddAttachmentOutcome {
    record Added(TicketNumber number, String key, long version) implements AddAttachmentOutcome {}
    record NotFound(TicketNumber number) implements AddAttachmentOutcome {}
    record NotAllowed(String reason) implements AddAttachmentOutcome {}
    record NotOpen(TicketNumber number, TicketState state) implements AddAttachmentOutcome {}
    record LimitReached(TicketNumber number, int limit) implements AddAttachmentOutcome {}
    record Conflict(TicketNumber number) implements AddAttachmentOutcome {}
}
