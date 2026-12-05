package com.example.helpdesk.tickets.application;

import static com.example.helpdesk.kernel.ActorBuilder.anAgent;
import static com.example.helpdesk.tickets.domain.TicketBuilder.aTicket;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.DirectUnitOfWork;
import com.example.helpdesk.kernel.MutableClock;
import com.example.helpdesk.kernel.Permission;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.tickets.application.ReviewSuggestionOutcome.Done;
import com.example.helpdesk.tickets.application.ReviewSuggestionOutcome.NoSuggestion;
import com.example.helpdesk.tickets.application.ReviewSuggestionOutcome.NotAllowed;
import com.example.helpdesk.tickets.domain.Category;
import com.example.helpdesk.tickets.domain.ContractLevel;
import com.example.helpdesk.tickets.domain.CriticalPriorityPolicy;
import com.example.helpdesk.tickets.domain.Decision;
import com.example.helpdesk.tickets.domain.Priority;
import com.example.helpdesk.tickets.domain.TicketReclassified;
import com.example.helpdesk.tickets.domain.TriageSuggestion;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ReviewSuggestionTest {

    private final MutableClock clock = MutableClock.at("2026-11-02T09:00:00Z");
    private final InMemoryTickets tickets = new InMemoryTickets();
    private final InMemoryTriageSuggestions suggestions = new InMemoryTriageSuggestions();
    private final RecordingTicketEvents events = new RecordingTicketEvents();
    private final ReviewSuggestion reviewSuggestion = new ReviewSuggestionService(tickets, suggestions,
            new InMemoryCustomerContracts().with("acme", ContractLevel.STANDARD), new CriticalPriorityPolicy(),
            events, new TicketAccess(), new NoAuditTrail(), new DirectUnitOfWork(), clock);

    @Test
    void accepted_parts_change_the_ticket_and_the_decisions_are_recorded() {
        var ticket = tickets.store(aTicket().of("acme").about(Category.NETWORK).assignedTo("network", "agent-0815").build());
        suggestions.save(new TriageSuggestion(ticket.id(), Optional.of(Category.SOFTWARE), Optional.of(Priority.HIGH),
                Optional.of(new TeamId("collaboration")), Optional.of("Outlook fails.")));

        var outcome = reviewSuggestion.review(new ReviewSuggestionCommand(ticket.number(), "SOFTWARE", "NORMAL", true,
                ticket.version()), anAgent("agent-0815").inTeam("network").build());

        assertThat(outcome).isInstanceOfSatisfying(Done.class, done -> {
            assertThat(done.review().category()).isEqualTo(Decision.ACCEPTED);
            assertThat(done.review().priority()).isEqualTo(Decision.CHANGED);
            assertThat(done.review().team()).isEqualTo(Decision.ACCEPTED);
        });
        assertThat(events.published()).containsExactly(new TicketReclassified(ticket.id(), Category.SOFTWARE,
                Priority.NORMAL, Optional.of(new TeamId("collaboration")), clock.instant()));
        assertThat(suggestions.byTicket(ticket.id()).orElseThrow().isReviewed()).isTrue();
    }

    @Test
    void a_suggestion_is_reviewed_only_once() {
        var ticket = tickets.store(aTicket().assignedTo("network", "agent-0815").build());

        var outcome = reviewSuggestion.review(new ReviewSuggestionCommand(ticket.number(), null, null, false,
                ticket.version()), anAgent("agent-0815").inTeam("network").build());

        assertThat(outcome).isInstanceOf(NoSuggestion.class);
    }

    @Test
    void reviewing_needs_the_permission() {
        var ticket = tickets.store(aTicket().assignedTo("network", "agent-0815").build());

        var outcome = reviewSuggestion.review(new ReviewSuggestionCommand(ticket.number(), null, null, false,
                ticket.version()), anAgent("agent-0815").inTeam("network").without(Permission.REVIEW_SUGGESTIONS).build());

        assertThat(outcome).isInstanceOf(NotAllowed.class);
    }
}
