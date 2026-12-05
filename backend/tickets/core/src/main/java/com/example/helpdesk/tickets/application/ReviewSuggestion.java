package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;

public interface ReviewSuggestion {
    ReviewSuggestionOutcome review(ReviewSuggestionCommand command, Actor actor);
}
