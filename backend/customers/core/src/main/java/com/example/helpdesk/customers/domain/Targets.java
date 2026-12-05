package com.example.helpdesk.customers.domain;

import com.example.helpdesk.kernel.InvalidValue;
import java.time.Duration;
import java.util.Objects;

/** The business time allowed until the first response and until the resolution. */
public record Targets(Duration response, Duration resolution) {

    public Targets {
        Objects.requireNonNull(response, "response");
        Objects.requireNonNull(resolution, "resolution");
        if (response.isNegative() || response.isZero() || resolution.compareTo(response) < 0) {
            throw new InvalidValue("targets.order",
                    "Targets are positive, and the resolution takes at least as long as the response.");
        }
    }
}
