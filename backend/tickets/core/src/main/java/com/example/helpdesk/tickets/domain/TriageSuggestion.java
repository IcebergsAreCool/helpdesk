package com.example.helpdesk.tickets.domain;

import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UserId;
import java.time.Instant;
import java.util.Objects;
import java.util.Optional;

/**
 * A model's checked suggestion for a ticket: its own small aggregate, so that
 * saving it never conflicts with an agent's work on the ticket.
 */
public final class TriageSuggestion {

    private final TicketId ticket;
    private final Optional<Category> category;
    private final Optional<Priority> priority;
    private final Optional<TeamId> team;
    private final Optional<String> summary;
    private Review review;   // null until an agent reviewed it

    public TriageSuggestion(TicketId ticket, Optional<Category> category, Optional<Priority> priority,
                            Optional<TeamId> team, Optional<String> summary) {
        this(ticket, category, priority, team, summary, null);
    }

    private TriageSuggestion(TicketId ticket, Optional<Category> category, Optional<Priority> priority,
                             Optional<TeamId> team, Optional<String> summary, Review review) {
        this.ticket = Objects.requireNonNull(ticket, "ticket");
        this.category = Objects.requireNonNull(category, "category");
        this.priority = Objects.requireNonNull(priority, "priority");
        this.team = Objects.requireNonNull(team, "team");
        this.summary = Objects.requireNonNull(summary, "summary");
        this.review = review;
    }

    public static TriageSuggestion restore(TicketId ticket, Optional<Category> category,
                                           Optional<Priority> priority, Optional<TeamId> team,
                                           Optional<String> summary, Optional<Review> review) {
        return new TriageSuggestion(ticket, category, priority, team, summary, review.orElse(null));
    }

    /** A suggestion of which nothing passed the checks is not worth keeping. */
    public boolean isEmpty() {
        return category.isEmpty() && priority.isEmpty() && team.isEmpty() && summary.isEmpty();
    }

    public boolean isReviewed() {
        return review != null;
    }

    /**
     * Records what the agent chose. A part the agent kept as suggested is
     * accepted, a part they replaced is changed, and a part they left out is ignored.
     */
    public Review review(Optional<Category> chosenCategory, Optional<Priority> chosenPriority,
                         boolean teamAccepted, UserId by, Instant now) {
        if (review != null) {
            throw new IllegalStateException("The suggestion for " + ticket + " was already reviewed");
        }
        review = new Review(decide(category, chosenCategory), decide(priority, chosenPriority),
                team.isPresent() && teamAccepted ? Decision.ACCEPTED : Decision.IGNORED, by, now);
        return review;
    }

    private static <T> Decision decide(Optional<T> suggested, Optional<T> chosen) {
        if (chosen.isEmpty()) {
            return Decision.IGNORED;
        }
        return chosen.equals(suggested) ? Decision.ACCEPTED : Decision.CHANGED;
    }

    public TicketId ticket() { return ticket; }
    public Optional<Category> category() { return category; }
    public Optional<Priority> priority() { return priority; }
    public Optional<TeamId> team() { return team; }
    public Optional<String> summary() { return summary; }
    public Optional<Review> reviewed() { return Optional.ofNullable(review); }
}
