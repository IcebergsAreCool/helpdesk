package com.example.helpdesk.servicelevels.domain;

import static java.time.DayOfWeek.FRIDAY;
import static java.time.DayOfWeek.MONDAY;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.MutableClock;
import com.example.helpdesk.kernel.TicketId;
import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class ServiceLevelClockTest {

    // Monday, 2 November 2026, 09:00 UTC: opening time of a calendar in UTC
    private final MutableClock time = MutableClock.at("2026-11-02T09:00:00Z");
    private final TicketId ticket = new TicketId(UUID.randomUUID());
    private final ContractTerms terms = new ContractTerms(new CustomerId("acme"),
            new BusinessHours(ZoneOffset.UTC, LocalTime.of(9, 0), LocalTime.of(17, 0), EnumSet.range(MONDAY, FRIDAY), Set.of()),
            Map.of(Priority.LOW, new Targets(Duration.ofHours(8), Duration.ofHours(40)),
                   Priority.NORMAL, new Targets(Duration.ofHours(4), Duration.ofHours(16)),
                   Priority.HIGH, new Targets(Duration.ofHours(1), Duration.ofHours(8)),
                   Priority.CRITICAL, new Targets(Duration.ofMinutes(15), Duration.ofHours(4))),
            time.instant());

    private ServiceLevelClock started(Priority priority) {
        return ServiceLevelClock.start(ticket, new CustomerId("acme"), priority, time.instant());
    }

    @Test
    void a_warning_at_80_percent_and_another_when_the_time_is_up_each_only_once() {
        var clock = started(Priority.HIGH);
        clock.respond(time.instant());

        time.advance(Duration.ofMinutes(6 * 60 + 24));   // 80 percent of 8 hours
        clock.check(time.instant(), terms);
        clock.check(time.instant(), terms);
        time.advance(Duration.ofHours(2));
        clock.check(time.instant(), terms);

        assertThat(clock.pullEvents()).extracting(Object::getClass)
                .containsExactly(DeadlineAtRisk.class, DeadlineMissed.class);
    }

    @Test
    void the_response_deadline_ends_with_the_first_answer() {
        var clock = started(Priority.CRITICAL);

        time.advance(Duration.ofMinutes(13));
        clock.check(time.instant(), terms);
        clock.respond(time.instant());
        time.advance(Duration.ofMinutes(10));
        clock.check(time.instant(), terms);

        assertThat(clock.pullEvents()).containsExactly(
                new DeadlineAtRisk(ticket, Deadline.RESPONSE, time.instant().minus(Duration.ofMinutes(10))));
    }

    @Test
    void time_waiting_for_the_customer_does_not_count() {
        var clock = started(Priority.NORMAL);
        time.advance(Duration.ofHours(1));
        clock.pause(time.instant());
        time.advance(Duration.ofHours(5));
        clock.resume(time.instant());
        time.advance(Duration.ofHours(1));

        assertThat(clock.elapsed(time.instant(), terms.calendar())).isEqualTo(Duration.ofHours(2));
    }

    @Test
    void a_resolved_ticket_stops_the_clock_and_a_reopened_one_continues_without_the_time_in_between() {
        var clock = started(Priority.NORMAL);
        time.advance(Duration.ofHours(2));
        clock.stop(time.instant());
        time.advance(Duration.ofHours(3));
        assertThat(clock.elapsed(time.instant(), terms.calendar())).isEqualTo(Duration.ofHours(2));

        clock.resume(time.instant());
        time.advance(Duration.ofHours(1));

        assertThat(clock.elapsed(time.instant(), terms.calendar())).isEqualTo(Duration.ofHours(3));
    }

    @Test
    void a_stopped_clock_reports_nothing() {
        var clock = started(Priority.CRITICAL);
        clock.stop(time.instant());
        time.advance(Duration.ofDays(3));

        clock.check(time.instant(), terms);

        assertThat(clock.pullEvents()).isEmpty();
    }

    @Test
    void a_snapshot_restores_the_same_clock() {
        var clock = started(Priority.NORMAL);
        clock.pause(time.instant().plusSeconds(60));

        assertThat(ServiceLevelClock.restore(clock.snapshot()).snapshot()).isEqualTo(clock.snapshot());
    }
}
