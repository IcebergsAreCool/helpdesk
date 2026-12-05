package com.example.helpdesk.kernel;

import java.util.function.Supplier;

/** Runs the work directly. For core tests, whose fakes need no transactions. */
public final class DirectUnitOfWork implements UnitOfWork {

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        return work.get();
    }
}
