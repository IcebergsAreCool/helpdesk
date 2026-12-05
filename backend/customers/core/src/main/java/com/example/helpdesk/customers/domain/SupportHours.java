package com.example.helpdesk.customers.domain;

import com.example.helpdesk.kernel.InvalidValue;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Objects;
import java.util.Set;

/** When the contract's clock runs: opening hours on working days, in a time zone, without holidays. */
public record SupportHours(ZoneId zone, LocalTime opens, LocalTime closes, Set<DayOfWeek> workingDays,
                           Set<LocalDate> holidays) {

    public SupportHours {
        Objects.requireNonNull(zone, "zone");
        Objects.requireNonNull(opens, "opens");
        Objects.requireNonNull(closes, "closes");
        if (!opens.isBefore(closes)) {
            throw new InvalidValue("hours.order", "Support opens before it closes.");
        }
        if (workingDays.isEmpty()) {
            throw new InvalidValue("hours.days", "Support has at least one working day.");
        }
        workingDays = Set.copyOf(workingDays);
        holidays = Set.copyOf(holidays);
    }
}
