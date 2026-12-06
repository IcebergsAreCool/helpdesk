package com.example.helpdesk.kernel;

import java.util.function.Supplier;

/**
 * Runs work in one transaction. The core's own port, so that use cases control
 * their transactions without depending on a framework.
 */
public interface UnitOfWork {

    /** Runs the work in a new transaction, or joins the one that is already running. */
    <T> T inTransaction(Supplier<T> work);

    /**
     * Runs the work in a transaction, and again in a new one when someone else
     * changed the same data in the meantime. Only for changes that do not
     * depend on the version the user saw, such as a new comment: for those, a
     * concurrent change is no reason to fail. Use it only where no transaction
     * is running yet, because a failed transaction cannot be joined again.
     */
    default <T> T inTransactionRetrying(int attempts, Supplier<T> work) {
        for (int attempt = 1; ; attempt++) {
            try {
                return inTransaction(work);
            } catch (ConcurrentChange change) {
                if (attempt >= attempts) {
                    throw change;
                }
            }
        }
    }
}
