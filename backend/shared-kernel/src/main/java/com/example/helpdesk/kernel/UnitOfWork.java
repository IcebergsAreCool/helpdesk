package com.example.helpdesk.kernel;

import java.util.function.Supplier;

/**
 * Runs work in one transaction. The core's own port, so that use cases control
 * their transactions without depending on a framework.
 */
public interface UnitOfWork {

    /** Runs the work in a new transaction, or joins the one that is already running. */
    <T> T inTransaction(Supplier<T> work);
}
