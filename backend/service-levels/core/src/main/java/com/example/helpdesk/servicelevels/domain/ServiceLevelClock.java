package com.example.helpdesk.servicelevels.domain;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.servicelevels.domain.ClockSnapshot.Warning;
import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Measures one ticket's time against the deadlines of its customer's
 * contract. It starts when the ticket is created, pauses while the ticket
 * waits for the customer, and stops when the ticket is resolved. Every
 * method takes the time from the event, not the time of processing.
 */
public final class ServiceLevelClock {

    private final TicketId ticket;
    private final CustomerId customer;
    private Priority priority;
    private final Instant startedAt;
    private final List<Pause> pauses;
    private Instant respondedAt;   // null until the first answer to the customer
    private Instant stoppedAt;     // null while the ticket is open
    private final Set<Warning> reported;
    private final long version;
    private final List<ServiceLevelEvent> newEvents = new ArrayList<>();

    private ServiceLevelClock(ClockSnapshot snapshot) {
        this.ticket = Objects.requireNonNull(snapshot.ticket(), "ticket");
        this.customer = Objects.requireNonNull(snapshot.customer(), "customer");
        this.priority = Objects.requireNonNull(snapshot.priority(), "priority");
        this.startedAt = Objects.requireNonNull(snapshot.startedAt(), "startedAt");
        this.pauses = new ArrayList<>(snapshot.pauses());
        this.respondedAt = snapshot.respondedAt().orElse(null);
        this.stoppedAt = snapshot.stoppedAt().orElse(null);
        this.reported = snapshot.reported().isEmpty() ? EnumSet.noneOf(Warning.class) : EnumSet.copyOf(snapshot.reported());
        this.version = snapshot.version();
    }

    public static ServiceLevelClock start(TicketId ticket, CustomerId customer, Priority priority, Instant createdAt) {
        return new ServiceLevelClock(new ClockSnapshot(ticket, customer, priority, createdAt, List.of(),
                Optional.empty(), Optional.empty(), Set.of(), 0));
    }

    public static ServiceLevelClock restore(ClockSnapshot snapshot) {
        return new ServiceLevelClock(snapshot);
    }

    public ClockSnapshot snapshot() {
        return new ClockSnapshot(ticket, customer, priority, startedAt, pauses, Optional.ofNullable(respondedAt),
                Optional.ofNullable(stoppedAt), reported, version);
    }

    // --- What the Tickets module tells the clock -------------------------------

    public void pause(Instant at) {
        if (stoppedAt == null && !isPaused()) {
            pauses.add(new Pause(at, Optional.empty()));
        }
    }

    /** The customer replied, or the ticket was reopened: the clock counts again. */
    public void resume(Instant at) {
        stoppedAt = null;
        if (isPaused()) {
            var open = pauses.removeLast();
            pauses.add(new Pause(open.from(), Optional.of(at)));
        }
    }

    public void respond(Instant at) {
        if (respondedAt == null) {
            respondedAt = at;
        }
    }

    /** The ticket was resolved. The time until it is reopened, if ever, is a pause. */
    public void stop(Instant at) {
        if (stoppedAt != null) {
            return;
        }
        resume(at);
        pauses.add(new Pause(at, Optional.empty()));
        stoppedAt = at;
    }

    public void reprioritize(Priority newPriority) {
        priority = newPriority;
    }

    // --- Deadlines --------------------------------------------------------------

    /**
     * Compares the business time used so far with the contract's targets, and
     * records a warning at 80 percent and when the time is up, once per deadline.
     */
    public void check(Instant now, ContractTerms terms) {
        if (stoppedAt != null) {
            return;
        }
        var targets = terms.targetsFor(priority);
        if (respondedAt == null) {
            check(Deadline.RESPONSE, elapsed(now, terms.calendar()), targets.response(),
                    Warning.RESPONSE_AT_RISK, Warning.RESPONSE_MISSED, now);
        }
        check(Deadline.RESOLUTION, elapsed(now, terms.calendar()), targets.resolution(),
                Warning.RESOLUTION_AT_RISK, Warning.RESOLUTION_MISSED, now);
    }

    private void check(Deadline deadline, Duration used, Duration target, Warning atRisk, Warning missed, Instant now) {
        if (!reported.contains(atRisk) && used.compareTo(target.multipliedBy(8).dividedBy(10)) >= 0) {
            reported.add(atRisk);
            record(new DeadlineAtRisk(ticket, deadline, now));
        }
        if (!reported.contains(missed) && used.compareTo(target) >= 0) {
            reported.add(missed);
            record(new DeadlineMissed(ticket, deadline, now));
        }
    }

    /** The business time that counts against the deadlines: from the start, without the pauses. */
    public Duration elapsed(Instant now, BusinessCalendar calendar) {
        var end = stoppedAt != null ? stoppedAt : now;
        var paused = pauses.stream()
                .map(pause -> calendar.businessTimeBetween(pause.from(), pause.until().orElse(end)))
                .reduce(Duration.ZERO, Duration::plus);
        return calendar.businessTimeBetween(startedAt, end).minus(paused);
    }

    // --- Events and reading -----------------------------------------------------

    private void record(ServiceLevelEvent event) {
        newEvents.add(event);
    }

    public List<ServiceLevelEvent> pullEvents() {
        var events = List.copyOf(newEvents);
        newEvents.clear();
        return events;
    }

    public boolean isPaused() {
        return !pauses.isEmpty() && pauses.getLast().isOpen();
    }

    public boolean isRunning() {
        return stoppedAt == null;
    }

    public TicketId ticket() { return ticket; }
    public CustomerId customer() { return customer; }
    public Priority priority() { return priority; }
    public Optional<Instant> respondedAt() { return Optional.ofNullable(respondedAt); }
    public long version() { return version; }
}
