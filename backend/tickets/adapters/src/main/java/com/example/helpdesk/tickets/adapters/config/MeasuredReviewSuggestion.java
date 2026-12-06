package com.example.helpdesk.tickets.adapters.config;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.tickets.application.ReviewSuggestion;
import com.example.helpdesk.tickets.application.ReviewSuggestionCommand;
import com.example.helpdesk.tickets.application.ReviewSuggestionOutcome;
import com.example.helpdesk.tickets.domain.Decision;
import io.micrometer.core.instrument.MeterRegistry;
import java.util.Locale;

/**
 * Counts what agents do with the model's suggestions, per field: the most
 * useful measure of whether the suggestions help.
 */
final class MeasuredReviewSuggestion implements ReviewSuggestion {

    private final ReviewSuggestion next;
    private final MeterRegistry registry;

    MeasuredReviewSuggestion(ReviewSuggestion next, MeterRegistry registry) {
        this.next = next;
        this.registry = registry;
    }

    @Override
    public ReviewSuggestionOutcome review(ReviewSuggestionCommand command, Actor actor) {
        var outcome = next.review(command, actor);
        if (outcome instanceof ReviewSuggestionOutcome.Done(var _, long _, var review)) {
            count("category", review.category());
            count("priority", review.priority());
            count("team", review.team());
        }
        return outcome;
    }

    private void count(String field, Decision decision) {
        registry.counter("helpdesk.ai.suggestions.reviewed",
                "field", field, "result", decision.name().toLowerCase(Locale.ROOT)).increment();
    }
}
