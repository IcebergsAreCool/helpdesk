package com.example.helpdesk.customers.domain;

import com.example.helpdesk.kernel.InvalidValue;
import java.util.Arrays;
import java.util.Map;
import java.util.Objects;

/** A support contract: its level, its support hours, and its targets for every priority. */
public record Contract(ContractLevel level, SupportHours hours, Map<Priority, Targets> targets) {

    public Contract {
        Objects.requireNonNull(level, "level");
        Objects.requireNonNull(hours, "hours");
        targets = Map.copyOf(targets);
        if (!targets.keySet().containsAll(Arrays.asList(Priority.values()))) {
            throw new InvalidValue("targets.missing", "A contract has targets for every priority.");
        }
    }
}
