package com.example.helpdesk.servicelevels.application;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.servicelevels.domain.Priority;
import java.time.Instant;

public record StartClockCommand(TicketId ticket, CustomerId customer, Priority priority, Instant createdAt) {}
