package com.example.helpdesk.teams.adapters.config;

import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.platform.messaging.Outbox;
import com.example.helpdesk.platform.messaging.OutboxRelay;
import com.example.helpdesk.platform.messaging.OutgoingEvents;
import com.example.helpdesk.platform.messaging.ProcessedEvents;
import com.example.helpdesk.teams.adapters.messaging.OutboxTeamEvents;
import com.example.helpdesk.teams.adapters.messaging.TeamEventMapper;
import com.example.helpdesk.teams.application.AssignmentService;
import com.example.helpdesk.teams.application.Assignments;
import com.example.helpdesk.teams.application.Escalations;
import com.example.helpdesk.teams.application.MaintainTeams;
import com.example.helpdesk.teams.application.MaintainTeamsService;
import com.example.helpdesk.teams.application.RecordEscalation;
import com.example.helpdesk.teams.application.RecordEscalationService;
import com.example.helpdesk.teams.application.TeamEvents;
import com.example.helpdesk.teams.application.Teams;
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
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.reactive.messaging.Channel;

/** The composition root of the Teams module. */
@ApplicationScoped
class TeamsConfiguration {

    /**
     * The module's outgoing channel. A field rather than a parameter of the
     * producer, so that Quarkus finds the emitter when it builds the application.
     */
    @Inject
    @Channel("teams-out")
    MutinyEmitter<String> outgoing;

    @Produces
    @Singleton
    @Identifier("teams")
    Outbox outbox(@PersistenceUnit("teams") EntityManager entityManager) {
        return new Outbox("teams", entityManager);
    }

    @Produces
    @Singleton
    @Identifier("teams")
    OutboxRelay outboxRelay(@Identifier("teams") Outbox outbox, Clock clock, MeterRegistry registry) {
        return new OutboxRelay(outbox, outgoing, clock, registry);
    }

    @Produces
    @Singleton
    @Identifier("teams")
    ProcessedEvents processedEvents(@PersistenceUnit("teams") EntityManager entityManager, Clock clock) {
        return new ProcessedEvents(entityManager, clock);
    }

    @Produces
    @Singleton
    TeamEvents teamEvents(@Identifier("teams") Outbox outbox, ObjectMapper json) {
        return new OutboxTeamEvents(outbox, new TeamEventMapper(new OutgoingEvents(json)));
    }

    /** One service for three use cases: assigning, reassigning, and following the workload. */
    @Produces
    @Singleton
    AssignmentService assignments(Teams teams, Assignments assignments, TeamEvents events,
                                  @ConfigProperty(name = "helpdesk.teams.first-level", defaultValue = "first-level")
                                  String firstLevel,
                                  UnitOfWork unitOfWork, Clock clock) {
        return new AssignmentService(teams, assignments, events, new TeamId(firstLevel), unitOfWork, clock);
    }

    @Produces
    @Singleton
    MaintainTeams maintainTeams(Teams teams, TeamEvents events, UnitOfWork unitOfWork, Clock clock) {
        return new MaintainTeamsService(teams, events, unitOfWork, clock);
    }

    @Produces
    @Singleton
    RecordEscalation recordEscalation(Assignments assignments, Escalations escalations, UnitOfWork unitOfWork) {
        return new RecordEscalationService(assignments, escalations, unitOfWork);
    }
}
