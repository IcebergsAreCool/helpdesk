package com.example.helpdesk.platform.transactions;

import com.example.helpdesk.kernel.UnitOfWork;
import io.quarkus.narayana.jta.QuarkusTransaction;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.function.Supplier;

/** The core's transaction port, implemented with Quarkus's programmatic transaction API. */
@ApplicationScoped
public class QuarkusUnitOfWork implements UnitOfWork {

    @Override
    public <T> T inTransaction(Supplier<T> work) {
        return QuarkusTransaction.joiningExisting().call(work::get);
    }
}
