package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.tickets.domain.TriageSuggestion;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class InMemoryTriageSuggestions implements TriageSuggestions {

    private final Map<TicketId, TriageSuggestion> suggestions = new HashMap<>();

    @Override
    public Optional<TriageSuggestion> byTicket(TicketId ticket) {
        return Optional.ofNullable(suggestions.get(ticket))
                .map(s -> TriageSuggestion.restore(s.ticket(), s.category(), s.priority(), s.team(),
                        s.summary(), s.reviewed()));
    }

    @Override
    public void save(TriageSuggestion suggestion) {
        suggestions.put(suggestion.ticket(), suggestion);
    }
}
