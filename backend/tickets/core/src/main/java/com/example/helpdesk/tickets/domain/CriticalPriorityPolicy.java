package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.Violation;
import java.util.Optional;

/** Critical priority is reserved for outages and premium contracts. */
public final class CriticalPriorityPolicy {

    public Optional<Violation> check(Priority requested, Category category, ContractLevel contract) {
        if (requested == Priority.CRITICAL
                && category != Category.OUTAGE
                && contract != ContractLevel.PREMIUM) {
            return Optional.of(new Violation("priority", "priority.critical-not-allowed",
                    "Critical priority is reserved for outages and premium contracts."));
        }
        return Optional.empty();
    }
}
