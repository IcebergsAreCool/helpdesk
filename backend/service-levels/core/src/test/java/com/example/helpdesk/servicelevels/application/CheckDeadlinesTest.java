package com.example.helpdesk.servicelevels.application;

import static java.time.DayOfWeek.FRIDAY;
import static java.time.DayOfWeek.MONDAY;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.DirectUnitOfWork;
import com.example.helpdesk.kernel.MutableClock;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.servicelevels.domain.BusinessHours;
import com.example.helpdesk.servicelevels.domain.ContractTerms;
import com.example.helpdesk.servicelevels.domain.DeadlineMissed;
import com.example.helpdesk.servicelevels.domain.Priority;
import com.example.helpdesk.servicelevels.domain.Targets;
import java.time.Duration;
import java.time.LocalTime;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import org.junit.jupiter.api.Test;

class CheckDeadlinesTest {

    private final MutableClock time = MutableClock.at("2026-11-02T09:00:00Z");
    private final InMemoryClocks clocks = new InMemoryClocks();
    private final InMemoryContractTerms terms = new InMemoryContractTerms();
    private final RecordingServiceLevelEvents events = new RecordingServiceLevelEvents();
    private final ClockService clockService = new ClockService(clocks, new DirectUnitOfWork());
    private final CheckDeadlines checkDeadlines = new CheckDeadlinesService(clocks, terms, events,
            new DirectUnitOfWork(), time);
    private final Actor tickets = Actor.forEvent("tickets");

    private ContractTerms termsFor(String customer) {
        var targets = new Targets(Duration.ofMinutes(30), Duration.ofHours(2));
        return new ContractTerms(new CustomerId(customer),
                new BusinessHours(ZoneOffset.UTC, LocalTime.of(9, 0), LocalTime.of(17, 0), EnumSet.range(MONDAY, FRIDAY), Set.of()),
                Map.of(Priority.LOW, targets, Priority.NORMAL, targets, Priority.HIGH, targets, Priority.CRITICAL, targets),
                time.instant());
    }

    @Test
    void the_same_event_twice_starts_one_clock() {
        var ticket = new TicketId(UUID.randomUUID());
        var command = new StartClockCommand(ticket, new CustomerId("acme"), Priority.NORMAL, time.instant());

        clockService.start(command, tickets);
        clockService.start(command, tickets);

        assertThat(clocks.count()).isEqualTo(1);
    }

    @Test
    void a_clock_whose_contract_arrives_late_still_counts_from_the_creation_of_the_ticket() {
        var ticket = new TicketId(UUID.randomUUID());
        clockService.start(new StartClockCommand(ticket, new CustomerId("newcomer"), Priority.NORMAL, time.instant()), tickets);
        time.advance(Duration.ofHours(3));
        checkDeadlines.checkAll();
        assertThat(events.published()).isEmpty();

        terms.record(termsFor("newcomer"));
        checkDeadlines.checkAll();

        assertThat(events.published()).filteredOn(DeadlineMissed.class::isInstance).hasSize(2);
    }
}
