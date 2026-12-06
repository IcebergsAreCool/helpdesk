package com.example.helpdesk.tickets.domain;

import java.time.Instant;

/** Closed for good. It keeps the solution, which customers and the search for similar tickets still need. */
public record Closed(Instant at, String solution) implements TicketState {}
