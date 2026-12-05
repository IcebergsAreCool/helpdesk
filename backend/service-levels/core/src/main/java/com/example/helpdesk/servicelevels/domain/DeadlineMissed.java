package com.example.helpdesk.servicelevels.domain;

import com.example.helpdesk.kernel.TicketId;
import java.time.Instant;

public record DeadlineMissed(TicketId ticket, Deadline deadline, Instant at) implements ServiceLevelEvent {
}
