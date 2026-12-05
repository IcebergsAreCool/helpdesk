package com.example.helpdesk.servicelevels.application;

import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.servicelevels.domain.ServiceLevelClock;
import java.util.List;
import java.util.Optional;

public interface Clocks {
    Optional<ServiceLevelClock> byTicket(TicketId ticket);
    void add(ServiceLevelClock clock);
    long update(ServiceLevelClock clock);   // may throw ConcurrentChange
    /** Running clocks, for the regular check of the deadlines. */
    List<TicketId> running(int limit, Optional<TicketId> after);
}
