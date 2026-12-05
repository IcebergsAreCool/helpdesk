package com.example.helpdesk.servicelevels.domain;

import com.example.helpdesk.kernel.TicketId;
import java.time.Instant;

/** 80 percent of the time for a deadline has passed. */
public record DeadlineAtRisk(TicketId ticket, Deadline deadline, Instant at) implements ServiceLevelEvent {
}
