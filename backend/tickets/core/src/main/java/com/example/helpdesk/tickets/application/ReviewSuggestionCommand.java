package com.example.helpdesk.tickets.application;

import com.example.helpdesk.tickets.domain.TicketNumber;

/**
 * What the agent chose. A category or priority that is missing keeps the
 * ticket's current one, and counts as ignored. Accepting the team asks for the
 * ticket to be moved to the suggested team.
 */
public record ReviewSuggestionCommand(TicketNumber number, String category, String priority,
                                      boolean teamAccepted, long expectedVersion) {}
