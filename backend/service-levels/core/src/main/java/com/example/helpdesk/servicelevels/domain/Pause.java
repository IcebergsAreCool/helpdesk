package com.example.helpdesk.servicelevels.domain;

import java.time.Instant;
import java.util.Optional;

/** A time while the ticket waited for the customer. The clock does not count it. */
public record Pause(Instant from, Optional<Instant> until) {

    public boolean isOpen() {
        return until.isEmpty();
    }
}
