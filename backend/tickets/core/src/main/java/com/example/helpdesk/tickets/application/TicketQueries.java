package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Page;
import com.example.helpdesk.kernel.PageRequest;
import com.example.helpdesk.tickets.domain.TicketNumber;
import java.time.Instant;
import java.util.List;

/** Lists of tickets. Every list for people is limited by a {@link Visibility}. */
public interface TicketQueries {
    Page<TicketSummary> find(TicketFilter filter, Visibility visibility, PageRequest page);

    /** Resolved tickets whose resolution is older than the given time, for the closing job. */
    List<TicketNumber> resolvedBefore(Instant time, int limit);
}
