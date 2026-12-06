package com.example.helpdesk.customers.adapters.config;

import com.example.helpdesk.customers.adapters.messaging.CustomerEventMapper;
import com.example.helpdesk.customers.adapters.messaging.OutboxCustomerEvents;
import com.example.helpdesk.customers.application.CustomerEvents;
import com.example.helpdesk.customers.application.Customers;
import com.example.helpdesk.customers.application.MaintainCustomers;
import com.example.helpdesk.customers.application.MaintainCustomersService;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.platform.messaging.Outbox;
import com.example.helpdesk.platform.messaging.OutboxRelay;
import com.example.helpdesk.platform.messaging.OutgoingEvents;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.smallrye.reactive.messaging.MutinyEmitter;
import io.smallrye.common.annotation.Identifier;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import org.eclipse.microprofile.reactive.messaging.Channel;

/** The composition root of the Customers module. */
@ApplicationScoped
class CustomersConfiguration {

    /**
     * The module's outgoing channel. A field rather than a parameter of the
     * producer, so that Quarkus finds the emitter when it builds the application.
     */
    @Inject
    @Channel("customers-out")
    MutinyEmitter<String> outgoing;

    @Produces
    @Singleton
    @Identifier("customers")
    Outbox outbox(@PersistenceUnit("customers") EntityManager entityManager) {
        return new Outbox("customers", entityManager);
    }

    @Produces
    @Singleton
    @Identifier("customers")
    OutboxRelay outboxRelay(@Identifier("customers") Outbox outbox, Clock clock,
                            MeterRegistry registry) {
        return new OutboxRelay(outbox, outgoing, clock, registry);
    }

    @Produces
    @Singleton
    CustomerEvents customerEvents(@Identifier("customers") Outbox outbox, ObjectMapper json) {
        return new OutboxCustomerEvents(outbox, new CustomerEventMapper(new OutgoingEvents(json)));
    }

    @Produces
    @Singleton
    MaintainCustomers maintainCustomers(Customers customers, CustomerEvents events, UnitOfWork unitOfWork,
                                        Clock clock) {
        return new MaintainCustomersService(customers, events, unitOfWork, clock);
    }
}
