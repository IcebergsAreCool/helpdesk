package com.example.helpdesk.servicelevels.domain;

import java.time.Duration;
import java.time.Instant;

/** Measures time the way a contract counts it. */
public sealed interface BusinessCalendar permits BusinessHours {
    Duration businessTimeBetween(Instant from, Instant to);
}
