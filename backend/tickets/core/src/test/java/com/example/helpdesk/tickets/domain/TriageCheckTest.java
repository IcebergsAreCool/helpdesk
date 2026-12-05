package com.example.helpdesk.tickets.domain;

import static com.example.helpdesk.tickets.domain.TicketBuilder.aTicket;
import static org.assertj.core.api.Assertions.assertThat;

import com.example.helpdesk.kernel.TeamId;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.Test;

class TriageCheckTest {

    private final TriageCheck check = new TriageCheck(new CriticalPriorityPolicy());
    private final Ticket ticket = aTicket().build();
    private final Set<TeamId> teams = Set.of(new TeamId("network"), new TeamId("collaboration"));

    @Test
    void a_valid_proposal_becomes_a_suggestion() {
        var suggestion = check.check(new TriageProposal("software", "HIGH", "collaboration", " Outlook fails. "),
                ticket, ContractLevel.STANDARD, teams);

        assertThat(suggestion.category()).contains(Category.SOFTWARE);
        assertThat(suggestion.priority()).contains(Priority.HIGH);
        assertThat(suggestion.team()).contains(new TeamId("collaboration"));
        assertThat(suggestion.summary()).contains("Outlook fails.");
    }

    @Test
    void an_unknown_category_is_dropped_and_takes_the_priority_with_it() {
        var suggestion = check.check(new TriageProposal("coffee", "HIGH", "network", null),
                ticket, ContractLevel.STANDARD, teams);

        assertThat(suggestion.category()).isEmpty();
        assertThat(suggestion.priority()).isEmpty();
        assertThat(suggestion.team()).contains(new TeamId("network"));
    }

    @Test
    void a_team_that_does_not_serve_the_customer_is_dropped() {
        var suggestion = check.check(new TriageProposal("NETWORK", "LOW", "executive-support", null),
                ticket, ContractLevel.STANDARD, teams);

        assertThat(suggestion.team()).isEmpty();
    }

    @Test
    void a_critical_priority_for_a_printer_problem_is_dropped() {
        var suggestion = check.check(new TriageProposal("HARDWARE", "CRITICAL", null, null),
                ticket, ContractLevel.STANDARD, teams);

        assertThat(suggestion.category()).contains(Category.HARDWARE);
        assertThat(suggestion.priority()).isEmpty();
    }

    @Test
    void an_overlong_summary_is_dropped() {
        var suggestion = check.check(new TriageProposal(null, null, null, "x".repeat(501)),
                ticket, ContractLevel.STANDARD, teams);

        assertThat(suggestion.isEmpty()).isTrue();
    }

    @Test
    void the_review_records_what_the_agent_did_with_each_part() {
        var suggestion = check.check(new TriageProposal("SOFTWARE", "HIGH", "collaboration", null),
                ticket, ContractLevel.STANDARD, teams);

        var review = suggestion.review(Optional.of(Category.SOFTWARE), Optional.of(Priority.NORMAL), false,
                new com.example.helpdesk.kernel.UserId("agent-0815"), ticket.createdAt());

        assertThat(review.category()).isEqualTo(Decision.ACCEPTED);
        assertThat(review.priority()).isEqualTo(Decision.CHANGED);
        assertThat(review.team()).isEqualTo(Decision.IGNORED);
    }
}
