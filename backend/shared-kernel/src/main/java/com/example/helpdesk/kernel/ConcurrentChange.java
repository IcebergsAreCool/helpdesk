package com.example.helpdesk.kernel;

/**
 * Thrown by a persistence adapter when someone else changed an aggregate
 * since it was loaded. Use cases turn it into a conflict outcome.
 */
public final class ConcurrentChange extends RuntimeException {

    public ConcurrentChange() {
        super("Changed by someone else in the meantime");
    }
}
