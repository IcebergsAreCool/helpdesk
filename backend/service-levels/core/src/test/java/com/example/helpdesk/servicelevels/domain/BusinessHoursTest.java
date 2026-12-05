package com.example.helpdesk.servicelevels.domain;

import static java.time.DayOfWeek.FRIDAY;
import static java.time.DayOfWeek.MONDAY;
import static org.assertj.core.api.Assertions.assertThat;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.EnumSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class BusinessHoursTest {

    private static final ZoneId BERLIN = ZoneId.of("Europe/Berlin");

    @ParameterizedTest(name = "from {0} to {1}: {2}")
    @CsvSource({
            "2026-11-06T16:00, 2026-11-09T10:00, PT2H",   // Friday afternoon to Monday morning
            "2026-11-09T07:00, 2026-11-09T08:30, PT0S",   // before opening time
            "2026-11-09T16:30, 2026-11-10T09:30, PT1H",   // evening to next morning
            "2026-12-24T16:00, 2026-12-28T10:00, PT2H",   // across a public holiday and a weekend
    })
    void counts_business_hours(LocalDateTime from, LocalDateTime to, Duration expected) {
        var calendar = new BusinessHours(BERLIN, LocalTime.of(9, 0), LocalTime.of(17, 0),
                EnumSet.range(MONDAY, FRIDAY), Set.of(LocalDate.of(2026, 12, 25)));

        var counted = calendar.businessTimeBetween(
                from.atZone(BERLIN).toInstant(), to.atZone(BERLIN).toInstant());

        assertThat(counted).isEqualTo(expected);
    }

    @Test
    void a_day_with_the_change_to_summer_time_still_has_eight_business_hours() {
        // Berlin changes to summer time on Sunday, 29 March 2026; this calendar works on Sundays
        var calendar = new BusinessHours(BERLIN, LocalTime.of(9, 0), LocalTime.of(17, 0),
                EnumSet.allOf(DayOfWeek.class), Set.of());

        var counted = calendar.businessTimeBetween(
                LocalDateTime.parse("2026-03-29T00:00").atZone(BERLIN).toInstant(),
                LocalDateTime.parse("2026-03-29T23:59").atZone(BERLIN).toInstant());

        assertThat(counted).isEqualTo(Duration.ofHours(8));
    }
}
