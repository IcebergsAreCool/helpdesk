package com.example.helpdesk.servicelevels.domain;

import java.time.Duration;
import java.util.Objects;

/** How much business time a ticket of one priority may take, for its first response and its resolution. */
public record Targets(Duration response, Duration resolution) {

    public Targets {
        Objects.requireNonNull(response, "response");
        Objects.requireNonNull(resolution, "resolution");
        if (response.isNegative() || response.isZero() || resolution.compareTo(response) < 0) {
            throw new IllegalArgumentException("Targets are positive, and the resolution takes at least as long as the response");
        }
    }

    public Duration of(Deadline deadline) {
        return switch (deadline) {
            case RESPONSE -> response;
            case RESOLUTION -> resolution;
        };
    }
}
