package com.example.helpdesk.servicelevels.domain;

import com.example.helpdesk.kernel.CustomerId;
import java.time.Instant;
import java.util.Map;
import java.util.Objects;

/** The module's local copy of a customer's contract: its calendar and its targets per priority. */
public record ContractTerms(CustomerId customer, BusinessCalendar calendar,
                            Map<Priority, Targets> targets, Instant changedAt) {

    public ContractTerms {
        Objects.requireNonNull(customer, "customer");
        Objects.requireNonNull(calendar, "calendar");
        targets = Map.copyOf(targets);
        Objects.requireNonNull(changedAt, "changedAt");
        for (var priority : Priority.values()) {
            if (!targets.containsKey(priority)) {
                throw new IllegalArgumentException("A contract has targets for every priority; missing " + priority);
            }
        }
    }

    public Targets targetsFor(Priority priority) {
        return targets.get(priority);
    }
}
