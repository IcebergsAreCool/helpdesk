package com.example.helpdesk.tickets.domain;

import java.time.Instant;

public record Resolved(Instant at, String solution) implements TicketState {}
