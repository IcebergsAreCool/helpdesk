package com.example.helpdesk.tickets.application;

import com.example.helpdesk.tickets.application.SimilarTickets.SimilarTicket;
import com.example.helpdesk.tickets.domain.TicketNumber;
import java.util.List;

public sealed interface FindSimilarTicketsOutcome {
    record Found(List<SimilarTicket> tickets) implements FindSimilarTicketsOutcome {}
    record NotFound(TicketNumber number) implements FindSimilarTicketsOutcome {}
    record NotAllowed(String reason) implements FindSimilarTicketsOutcome {}
}
