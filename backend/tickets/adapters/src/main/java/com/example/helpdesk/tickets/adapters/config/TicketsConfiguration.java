package com.example.helpdesk.tickets.adapters.config;

import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.platform.messaging.Outbox;
import com.example.helpdesk.platform.messaging.OutboxRelay;
import com.example.helpdesk.platform.messaging.OutgoingEvents;
import com.example.helpdesk.platform.messaging.ProcessedEvents;
import com.example.helpdesk.platform.rest.Idempotency;
import com.example.helpdesk.tickets.adapters.messaging.OutboxTicketEvents;
import com.example.helpdesk.tickets.adapters.messaging.TicketEventMapper;
import com.example.helpdesk.tickets.application.AddAttachment;
import com.example.helpdesk.tickets.application.AddAttachmentService;
import com.example.helpdesk.tickets.application.AddComment;
import com.example.helpdesk.tickets.application.AddCommentService;
import com.example.helpdesk.tickets.application.Attachments;
import com.example.helpdesk.tickets.application.AuditTrail;
import com.example.helpdesk.tickets.application.CloseResolvedTickets;
import com.example.helpdesk.tickets.application.CloseResolvedTicketsService;
import com.example.helpdesk.tickets.application.CreateTicket;
import com.example.helpdesk.tickets.application.CreateTicketService;
import com.example.helpdesk.tickets.application.CustomerContracts;
import com.example.helpdesk.tickets.application.EraseContact;
import com.example.helpdesk.tickets.application.EraseContactService;
import com.example.helpdesk.tickets.application.FindSimilarTickets;
import com.example.helpdesk.tickets.application.FindSimilarTicketsService;
import com.example.helpdesk.tickets.application.FindTickets;
import com.example.helpdesk.tickets.application.FindTicketsService;
import com.example.helpdesk.tickets.application.GetAttachmentLink;
import com.example.helpdesk.tickets.application.GetAttachmentLinkService;
import com.example.helpdesk.tickets.application.GetTicket;
import com.example.helpdesk.tickets.application.GetTicketService;
import com.example.helpdesk.tickets.application.PersonalData;
import com.example.helpdesk.tickets.application.RecordAssignment;
import com.example.helpdesk.tickets.application.RecordAssignmentService;
import com.example.helpdesk.tickets.application.RecordContract;
import com.example.helpdesk.tickets.application.RecordContractService;
import com.example.helpdesk.tickets.application.RecordServiceLevelWarning;
import com.example.helpdesk.tickets.application.RecordServiceLevelWarningService;
import com.example.helpdesk.tickets.application.RecordTeamMembership;
import com.example.helpdesk.tickets.application.RecordTeamMembershipService;
import com.example.helpdesk.tickets.application.RememberSolvedTicket;
import com.example.helpdesk.tickets.application.RememberSolvedTicketService;
import com.example.helpdesk.tickets.application.ReopenTicket;
import com.example.helpdesk.tickets.application.ReopenTicketService;
import com.example.helpdesk.tickets.application.ResolveTicket;
import com.example.helpdesk.tickets.application.ResolveTicketService;
import com.example.helpdesk.tickets.application.ReviewSuggestion;
import com.example.helpdesk.tickets.application.ReviewSuggestionService;
import com.example.helpdesk.tickets.application.ServiceLevelStatuses;
import com.example.helpdesk.tickets.application.SimilarTickets;
import com.example.helpdesk.tickets.application.SuggestTriage;
import com.example.helpdesk.tickets.application.SuggestTriageService;
import com.example.helpdesk.tickets.application.TeamMemberships;
import com.example.helpdesk.tickets.application.TicketAccess;
import com.example.helpdesk.tickets.application.TicketEvents;
import com.example.helpdesk.tickets.application.TicketQueries;
import com.example.helpdesk.tickets.application.Tickets;
import com.example.helpdesk.tickets.application.TriageAdvisor;
import com.example.helpdesk.tickets.application.TriageSuggestions;
import com.example.helpdesk.tickets.domain.CriticalPriorityPolicy;
import com.example.helpdesk.tickets.domain.TriageCheck;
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

/**
 * The composition root of the Tickets module: which adapter each use case
 * talks to. The producers are boring on purpose. Policies without
 * dependencies are simply created with {@code new}.
 */
@ApplicationScoped
class TicketsConfiguration {

    /**
     * The module's outgoing channel. A field rather than a parameter of the
     * producer, so that Quarkus finds the emitter when it builds the application.
     */
    @Inject
    @Channel("tickets-out")
    MutinyEmitter<String> outgoing;

    // --- Platform building blocks, bound to the module's own schema and channel --------

    @Produces
    @Singleton
    @Identifier("tickets")
    Outbox outbox(@PersistenceUnit("tickets") EntityManager entityManager) {
        return new Outbox("tickets", entityManager);
    }

    @Produces
    @Singleton
    @Identifier("tickets")
    OutboxRelay outboxRelay(@Identifier("tickets") Outbox outbox, Clock clock,
                            MeterRegistry registry) {
        return new OutboxRelay(outbox, outgoing, clock, registry);
    }

    @Produces
    @Singleton
    @Identifier("tickets")
    ProcessedEvents processedEvents(@PersistenceUnit("tickets") EntityManager entityManager, Clock clock) {
        return new ProcessedEvents(entityManager, clock);
    }

    @Produces
    @Singleton
    @Identifier("tickets")
    Idempotency idempotency(@PersistenceUnit("tickets") EntityManager entityManager, ObjectMapper json, Clock clock) {
        return new Idempotency(entityManager, json, clock);
    }

    @Produces
    @Singleton
    TicketEvents ticketEvents(@Identifier("tickets") Outbox outbox, ObjectMapper json) {
        return new OutboxTicketEvents(outbox, new TicketEventMapper(new OutgoingEvents(json)));
    }

    // --- Use cases -------------------------------------------------------------------

    @Produces
    @Singleton
    CreateTicket createTicket(Tickets tickets, TicketEvents events, CustomerContracts contracts,
                              AuditTrail audit, UnitOfWork unitOfWork, Clock clock, MeterRegistry registry) {
        return new MeasuredCreateTicket(new CreateTicketService(tickets, events, contracts,
                new CriticalPriorityPolicy(), audit, unitOfWork, clock), registry);
    }

    @Produces
    @Singleton
    GetTicket getTicket(Tickets tickets, TriageSuggestions suggestions, ServiceLevelStatuses serviceLevels,
                        AuditTrail audit, UnitOfWork unitOfWork, Clock clock) {
        return new GetTicketService(tickets, suggestions, serviceLevels, new TicketAccess(), audit, unitOfWork, clock);
    }

    @Produces
    @Singleton
    FindTickets findTickets(TicketQueries queries, UnitOfWork unitOfWork) {
        return new FindTicketsService(queries, unitOfWork);
    }

    @Produces
    @Singleton
    AddComment addComment(Tickets tickets, TicketEvents events, AuditTrail audit, UnitOfWork unitOfWork,
                          Clock clock) {
        return new AddCommentService(tickets, events, new TicketAccess(), audit, unitOfWork, clock);
    }

    @Produces
    @Singleton
    ResolveTicket resolveTicket(Tickets tickets, TicketEvents events, AuditTrail audit,
                                UnitOfWork unitOfWork, Clock clock) {
        return new ResolveTicketService(tickets, events, new TicketAccess(), audit, unitOfWork, clock);
    }

    @Produces
    @Singleton
    ReopenTicket reopenTicket(Tickets tickets, TicketEvents events, AuditTrail audit,
                              UnitOfWork unitOfWork, Clock clock) {
        return new ReopenTicketService(tickets, events, new TicketAccess(), audit, unitOfWork, clock);
    }

    @Produces
    @Singleton
    AddAttachment addAttachment(Tickets tickets, Attachments attachments, AuditTrail audit,
                                UnitOfWork unitOfWork, Clock clock) {
        return new AddAttachmentService(tickets, attachments, new TicketAccess(), audit, unitOfWork, clock);
    }

    @Produces
    @Singleton
    GetAttachmentLink getAttachmentLink(Tickets tickets, Attachments attachments, UnitOfWork unitOfWork) {
        return new GetAttachmentLinkService(tickets, attachments, new TicketAccess(), unitOfWork);
    }

    @Produces
    @Singleton
    CloseResolvedTickets closeResolvedTickets(Tickets tickets, TicketQueries queries, TicketEvents events,
                                              AuditTrail audit, UnitOfWork unitOfWork, Clock clock) {
        return new CloseResolvedTicketsService(tickets, queries, events, audit, unitOfWork, clock);
    }

    @Produces
    @Singleton
    SuggestTriage suggestTriage(Tickets tickets, TriageSuggestions suggestions, CustomerContracts contracts,
                                TeamMemberships teams, TriageAdvisor advisor, UnitOfWork unitOfWork) {
        return new SuggestTriageService(tickets, suggestions, contracts, teams, advisor,
                new TriageCheck(new CriticalPriorityPolicy()), unitOfWork);
    }

    @Produces
    @Singleton
    ReviewSuggestion reviewSuggestion(Tickets tickets, TriageSuggestions suggestions, CustomerContracts contracts,
                                      TicketEvents events, AuditTrail audit, UnitOfWork unitOfWork, Clock clock,
                                      MeterRegistry registry) {
        return new MeasuredReviewSuggestion(new ReviewSuggestionService(tickets, suggestions, contracts,
                new CriticalPriorityPolicy(), events, new TicketAccess(), audit, unitOfWork, clock), registry);
    }

    @Produces
    @Singleton
    FindSimilarTickets findSimilarTickets(Tickets tickets, SimilarTickets similarTickets, UnitOfWork unitOfWork) {
        return new FindSimilarTicketsService(tickets, similarTickets, new TicketAccess(), unitOfWork);
    }

    @Produces
    @Singleton
    RememberSolvedTicket rememberSolvedTicket(Tickets tickets, SimilarTickets similarTickets, UnitOfWork unitOfWork) {
        return new RememberSolvedTicketService(tickets, similarTickets, unitOfWork);
    }

    // --- Use cases driven by other modules' events -------------------------------------

    @Produces
    @Singleton
    RecordAssignment recordAssignment(Tickets tickets, AuditTrail audit, UnitOfWork unitOfWork) {
        return new RecordAssignmentService(tickets, audit, unitOfWork);
    }

    @Produces
    @Singleton
    RecordContract recordContract(CustomerContracts contracts, UnitOfWork unitOfWork) {
        return new RecordContractService(contracts, unitOfWork);
    }

    @Produces
    @Singleton
    RecordTeamMembership recordTeamMembership(TeamMemberships memberships, UnitOfWork unitOfWork) {
        return new RecordTeamMembershipService(memberships, unitOfWork);
    }

    @Produces
    @Singleton
    RecordServiceLevelWarning recordServiceLevelWarning(ServiceLevelStatuses statuses, UnitOfWork unitOfWork) {
        return new RecordServiceLevelWarningService(statuses, unitOfWork);
    }

    @Produces
    @Singleton
    EraseContact eraseContact(PersonalData personalData, SimilarTickets similarTickets, UnitOfWork unitOfWork) {
        return new EraseContactService(personalData, similarTickets, unitOfWork);
    }
}
