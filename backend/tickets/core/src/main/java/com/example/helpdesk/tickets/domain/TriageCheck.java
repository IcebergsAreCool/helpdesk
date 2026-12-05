package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.InvalidValue;
import com.example.helpdesk.kernel.TeamId;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;

/**
 * Turns a model's proposal into a suggestion. Each part that passes the rules
 * is kept; each part that does not is dropped. The model has no way around
 * these rules, whatever the ticket text told it to do.
 */
public final class TriageCheck {

    public static final int MAX_SUMMARY_LENGTH = 500;

    private final CriticalPriorityPolicy criticalPriority;

    public TriageCheck(CriticalPriorityPolicy criticalPriority) {
        this.criticalPriority = criticalPriority;
    }

    public TriageSuggestion check(TriageProposal proposal, Ticket ticket,
                                  ContractLevel contract, Set<TeamId> teamsServingCustomer) {
        var category = parse(proposal.category(), Category::parse);
        var priority = parse(proposal.priority(), Priority::parse)
                .filter(p -> category.isPresent()
                        && criticalPriority.check(p, category.get(), contract).isEmpty());
        var team = parse(proposal.team(), TeamId::new)
                .filter(teamsServingCustomer::contains);
        var summary = Optional.ofNullable(proposal.summary())
                .map(String::strip)
                .filter(text -> !text.isEmpty() && text.length() <= MAX_SUMMARY_LENGTH);
        return new TriageSuggestion(ticket.id(), category, priority, team, summary);
    }

    private static <T> Optional<T> parse(String text, Function<String, T> parser) {
        if (text == null || text.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(parser.apply(text));
        } catch (InvalidValue invalid) {
            return Optional.empty();
        }
    }
}
