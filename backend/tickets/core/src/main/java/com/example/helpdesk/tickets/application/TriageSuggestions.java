package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.TicketId;
import com.example.helpdesk.tickets.domain.TriageSuggestion;
import java.util.Optional;

public interface TriageSuggestions {
    Optional<TriageSuggestion> byTicket(TicketId ticket);
    void save(TriageSuggestion suggestion);
}
