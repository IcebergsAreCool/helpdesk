package com.example.helpdesk.tickets.adapters.persistence;

import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.kernel.UserId;
import com.example.helpdesk.tickets.application.TriageSuggestions;
import com.example.helpdesk.tickets.domain.Category;
import com.example.helpdesk.tickets.domain.Decision;
import com.example.helpdesk.tickets.domain.Priority;
import com.example.helpdesk.tickets.domain.Review;
import com.example.helpdesk.tickets.domain.TriageSuggestion;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.Optional;

@ApplicationScoped
class JpaTriageSuggestions implements TriageSuggestions {

    @Override
    public Optional<TriageSuggestion> byTicket(TicketId ticket) {
        return TriageSuggestionEntity.<TriageSuggestionEntity>findByIdOptional(ticket.value())
                .map(JpaTriageSuggestions::toDomain);
    }

    @Override
    public void save(TriageSuggestion suggestion) {
        TriageSuggestionEntity entity = TriageSuggestionEntity.findById(suggestion.ticket().value());
        if (entity == null) {
            entity = new TriageSuggestionEntity();
            entity.ticketId = suggestion.ticket().value();
        }
        entity.category = suggestion.category().map(Enum::name).orElse(null);
        entity.priority = suggestion.priority().map(Enum::name).orElse(null);
        entity.teamId = suggestion.team().map(TeamId::value).orElse(null);
        entity.summary = suggestion.summary().orElse(null);
        var review = suggestion.reviewed();
        entity.categoryDecision = review.map(r -> r.category().name()).orElse(null);
        entity.priorityDecision = review.map(r -> r.priority().name()).orElse(null);
        entity.teamDecision = review.map(r -> r.team().name()).orElse(null);
        entity.reviewedBy = review.map(r -> r.by().value()).orElse(null);
        entity.reviewedAt = review.map(Review::at).orElse(null);
        // Only now: Hibernate inserts the state the entity has when it is persisted.
        if (!entity.isPersistent()) {
            entity.persist();
        }
    }

    private static TriageSuggestion toDomain(TriageSuggestionEntity e) {
        Optional<Review> review = e.reviewedAt == null
                ? Optional.empty()
                : Optional.of(new Review(Decision.valueOf(e.categoryDecision), Decision.valueOf(e.priorityDecision),
                        Decision.valueOf(e.teamDecision), new UserId(e.reviewedBy), e.reviewedAt));
        return TriageSuggestion.restore(new TicketId(e.ticketId),
                Optional.ofNullable(e.category).map(Category::valueOf),
                Optional.ofNullable(e.priority).map(Priority::valueOf),
                Optional.ofNullable(e.teamId).map(TeamId::new),
                Optional.ofNullable(e.summary),
                review);
    }
}
