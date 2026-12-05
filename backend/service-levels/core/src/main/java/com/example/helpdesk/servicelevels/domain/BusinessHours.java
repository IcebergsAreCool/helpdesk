package com.example.helpdesk.servicelevels.domain;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.Objects;
import java.util.Set;

/** Opening hours on working days, in a time zone, without public holidays. */
public record BusinessHours(ZoneId zone, LocalTime opens, LocalTime closes,
                            Set<DayOfWeek> workingDays, Set<LocalDate> holidays)
        implements BusinessCalendar {

    public BusinessHours {
        Objects.requireNonNull(zone, "zone");
        if (!opens.isBefore(closes)) {
            throw new IllegalArgumentException("A business day opens before it closes");
        }
        workingDays = Set.copyOf(workingDays);
        holidays = Set.copyOf(holidays);
    }

    @Override
    public Duration businessTimeBetween(Instant from, Instant to) {
        var total = Duration.ZERO;
        var lastDay = to.atZone(zone).toLocalDate();
        for (var day = from.atZone(zone).toLocalDate(); !day.isAfter(lastDay); day = day.plusDays(1)) {
            if (!workingDays.contains(day.getDayOfWeek()) || holidays.contains(day)) {
                continue;
            }
            var open = day.atTime(opens).atZone(zone).toInstant();
            var close = day.atTime(closes).atZone(zone).toInstant();
            var start = from.isAfter(open) ? from : open;
            var end = to.isBefore(close) ? to : close;
            if (start.isBefore(end)) {
                total = total.plus(Duration.between(start, end));
            }
        }
        return total;
    }
}
