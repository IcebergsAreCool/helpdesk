package com.example.helpdesk.servicelevels.adapters.config;

import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.platform.messaging.Outbox;
import com.example.helpdesk.platform.messaging.OutboxRelay;
import com.example.helpdesk.platform.messaging.OutgoingEvents;
import com.example.helpdesk.platform.messaging.ProcessedEvents;
import com.example.helpdesk.servicelevels.adapters.messaging.OutboxServiceLevelEvents;
import com.example.helpdesk.servicelevels.adapters.messaging.ServiceLevelEventMapper;
import com.example.helpdesk.servicelevels.application.CheckDeadlines;
import com.example.helpdesk.servicelevels.application.CheckDeadlinesService;
import com.example.helpdesk.servicelevels.application.ClockService;
import com.example.helpdesk.servicelevels.application.Clocks;
import com.example.helpdesk.servicelevels.application.ContractTermsCopies;
import com.example.helpdesk.servicelevels.application.GetServiceLevel;
import com.example.helpdesk.servicelevels.application.GetServiceLevelService;
import com.example.helpdesk.servicelevels.application.RecordContractTerms;
import com.example.helpdesk.servicelevels.application.RecordContractTermsService;
import com.example.helpdesk.servicelevels.application.ServiceLevelEvents;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.micrometer.core.instrument.MeterRegistry;
import io.quarkus.hibernate.orm.PersistenceUnit;
import io.smallrye.common.annotation.Identifier;
import io.smallrye.reactive.messaging.MutinyEmitter;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Produces;
import jakarta.inject.Inject;
import jakarta.inject.Singleton;
import jakarta.persistence.EntityManager;
import java.time.Clock;
import org.eclipse.microprofile.reactive.messaging.Channel;

/** The composition root of the Service levels module. */
@ApplicationScoped
class ServiceLevelsConfiguration {

    /**
     * The module's outgoing channel. A field rather than a parameter of the
     * producer, so that Quarkus finds the emitter when it builds the application.
     */
    @Inject
    @Channel("service-levels-out")
    MutinyEmitter<String> outgoing;

    @Produces
    @Singleton
    @Identifier("service-levels")
    Outbox outbox(@PersistenceUnit("service-levels") EntityManager entityManager) {
        return new Outbox("service-levels", entityManager);
    }

    @Produces
    @Singleton
    @Identifier("service-levels")
    OutboxRelay outboxRelay(@Identifier("service-levels") Outbox outbox, Clock clock,
                            MeterRegistry registry) {
        return new OutboxRelay(outbox, outgoing, clock, registry);
    }

    @Produces
    @Singleton
    @Identifier("service-levels")
    ProcessedEvents processedEvents(@PersistenceUnit("service-levels") EntityManager entityManager, Clock clock) {
        return new ProcessedEvents(entityManager, clock);
    }

    @Produces
    @Singleton
    ServiceLevelEvents serviceLevelEvents(@Identifier("service-levels") Outbox outbox, ObjectMapper json,
                                          MeterRegistry registry) {
        return new OutboxServiceLevelEvents(outbox, new ServiceLevelEventMapper(new OutgoingEvents(json)), registry);
    }

    /** One service for starting a clock and for every change to it. */
    @Produces
    @Singleton
    ClockService clocks(Clocks clocks, UnitOfWork unitOfWork) {
        return new ClockService(clocks, unitOfWork);
    }

    @Produces
    @Singleton
    CheckDeadlines checkDeadlines(Clocks clocks, ContractTermsCopies terms, ServiceLevelEvents events,
                                  UnitOfWork unitOfWork, Clock clock) {
        return new CheckDeadlinesService(clocks, terms, events, unitOfWork, clock);
    }

    @Produces
    @Singleton
    RecordContractTerms recordContractTerms(ContractTermsCopies copies, UnitOfWork unitOfWork) {
        return new RecordContractTermsService(copies, unitOfWork);
    }

    @Produces
    @Singleton
    GetServiceLevel getServiceLevel(Clocks clocks, ContractTermsCopies terms, UnitOfWork unitOfWork, Clock clock) {
        return new GetServiceLevelService(clocks, terms, unitOfWork, clock);
    }
}
