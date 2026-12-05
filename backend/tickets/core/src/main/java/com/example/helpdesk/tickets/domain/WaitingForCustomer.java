package com.example.helpdesk.tickets.domain;

import java.time.Instant;

public record WaitingForCustomer(Instant since) implements TicketState {}
