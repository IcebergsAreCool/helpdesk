package com.example.helpdesk.tickets.domain;

import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Hands out fresh ticket numbers, so that tests which store tickets in a real
 * database do not collide. Starts at a random place, far above the numbers
 * that the database's sequence hands out.
 */
public final class TestNumbers {

    private static final AtomicInteger NEXT = new AtomicInteger(ThreadLocalRandom.current().nextInt(500_000, 900_000));

    private TestNumbers() {}

    public static TicketNumber next() {
        return new TicketNumber("HD-%06d".formatted(NEXT.getAndIncrement()));
    }
}
