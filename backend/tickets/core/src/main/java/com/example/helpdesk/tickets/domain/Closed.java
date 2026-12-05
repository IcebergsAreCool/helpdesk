package com.example.helpdesk.tickets.domain;

import java.time.Instant;

public record Closed(Instant at) implements TicketState {}
