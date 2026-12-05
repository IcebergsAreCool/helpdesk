package com.example.helpdesk.servicelevels.domain;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TicketId;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** All data of a clock, for storing and loading it. */
public record ClockSnapshot(TicketId ticket, CustomerId customer, Priority priority, Instant startedAt,
                            List<Pause> pauses, Optional<Instant> respondedAt, Optional<Instant> stoppedAt,
                            Set<Warning> reported, long version) {

    /** A warning that the clock reports once per deadline. */
    public enum Warning {
        RESPONSE_AT_RISK, RESPONSE_MISSED, RESOLUTION_AT_RISK, RESOLUTION_MISSED
    }

    public ClockSnapshot {
        pauses = List.copyOf(pauses);
        reported = Set.copyOf(reported);
    }
}
