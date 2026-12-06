package com.example.helpdesk.tickets.adapters.rest;

import com.example.helpdesk.tickets.application.SimilarTickets.SimilarTicket;

public record SimilarTicketDetails(String number, String title, String solution) {

    static SimilarTicketDetails from(SimilarTicket ticket) {
        return new SimilarTicketDetails(ticket.number().value(), ticket.title(), ticket.solution());
    }
}
