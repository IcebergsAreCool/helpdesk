package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.ConcurrentChange;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.kernel.Values;
import com.example.helpdesk.kernel.Violation;
import com.example.helpdesk.tickets.application.ReviewSuggestionOutcome.Conflict;
import com.example.helpdesk.tickets.application.ReviewSuggestionOutcome.Done;
import com.example.helpdesk.tickets.application.ReviewSuggestionOutcome.NoSuggestion;
import com.example.helpdesk.tickets.application.ReviewSuggestionOutcome.NotAllowed;
import com.example.helpdesk.tickets.application.ReviewSuggestionOutcome.NotFound;
import com.example.helpdesk.tickets.application.ReviewSuggestionOutcome.NotOpen;
import com.example.helpdesk.tickets.application.ReviewSuggestionOutcome.Rejected;
import com.example.helpdesk.tickets.domain.Category;
import com.example.helpdesk.tickets.domain.CriticalPriorityPolicy;
import com.example.helpdesk.tickets.domain.Priority;
import com.example.helpdesk.tickets.domain.TicketNotOpen;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;

/**
 * Applies the parts of a suggestion that the agent accepted, with the same
 * rules as a manual change, and records what the agent did with each part.
 */
public final class ReviewSuggestionService implements ReviewSuggestion {

    private final Tickets tickets;
    private final TriageSuggestions suggestions;
    private final CustomerContracts contracts;
    private final CriticalPriorityPolicy criticalPriority;
    private final TicketEvents events;
    private final TicketAccess access;
    private final AuditTrail audit;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public ReviewSuggestionService(Tickets tickets, TriageSuggestions suggestions, CustomerContracts contracts,
                                   CriticalPriorityPolicy criticalPriority, TicketEvents events,
                                   TicketAccess access, AuditTrail audit, UnitOfWork unitOfWork, Clock clock) {
        this.tickets = tickets;
        this.suggestions = suggestions;
        this.contracts = contracts;
        this.criticalPriority = criticalPriority;
        this.events = events;
        this.access = access;
        this.audit = audit;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    @Override
    public ReviewSuggestionOutcome review(ReviewSuggestionCommand command, Actor actor) {
        var violations = new ArrayList<Violation>();
        var category = optional("category", command.category(), Category::parse, violations);
        var priority = optional("priority", command.priority(), Priority::parse, violations);
        try {
            return unitOfWork.inTransaction(() -> {
                var found = tickets.byNumber(command.number()).filter(ticket -> access.maySee(actor, ticket));
                if (found.isEmpty()) {
                    return new NotFound(command.number());
                }
                var ticket = found.get();
                if (!access.mayReview(actor, ticket)) {
                    return new NotAllowed("Only an agent of the assigned team may review the suggestion.");
                }
                if (ticket.version() != command.expectedVersion()) {
                    return new Conflict(ticket.number());
                }
                var pending = suggestions.byTicket(ticket.id()).filter(suggestion -> !suggestion.isReviewed());
                if (pending.isEmpty()) {
                    return new NoSuggestion(ticket.number());
                }
                var suggestion = pending.get();
                var newCategory = category.orElse(ticket.category());
                var newPriority = priority.orElse(ticket.priority());
                criticalPriority.check(newPriority, newCategory, contracts.levelOf(ticket.customer()))
                        .ifPresent(violations::add);
                if (!violations.isEmpty()) {
                    return new Rejected(List.copyOf(violations));
                }
                var now = clock.instant();
                Optional<TeamId> moveTo = command.teamAccepted() ? suggestion.team() : Optional.empty();
                try {
                    ticket.reclassify(newCategory, newPriority, moveTo, now);
                } catch (TicketNotOpen notOpen) {
                    return new NotOpen(notOpen.number(), notOpen.state());
                }
                var review = suggestion.review(category, priority, command.teamAccepted(), actor.user(), now);
                var version = tickets.update(ticket);
                suggestions.save(suggestion);
                events.publish(ticket.pullEvents());
                audit.record(actor, "suggestion.reviewed", ticket.number());
                return new Done(ticket.number(), version, review);
            });
        } catch (ConcurrentChange change) {
            return new Conflict(command.number());
        }
    }

    /** A part the agent left out is not a violation: it keeps the ticket's current value. */
    private static <T> Optional<T> optional(String field, String input, Function<String, T> parser,
                                            List<Violation> violations) {
        if (input == null || input.isBlank()) {
            return Optional.empty();
        }
        return Values.parse(field, input, parser, violations);
    }
}
