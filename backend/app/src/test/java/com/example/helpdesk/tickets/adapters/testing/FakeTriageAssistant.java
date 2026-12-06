package com.example.helpdesk.tickets.adapters.testing;

import com.example.helpdesk.tickets.adapters.ai.TriageAnswer;
import com.example.helpdesk.tickets.adapters.ai.TriageAssistant;
import jakarta.annotation.Priority;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.inject.Alternative;

/**
 * Replaces the language model in tests with a fixed answer. The quality of
 * the real model is measured with the evaluation set, not here (Chapter 20).
 */
@Alternative
@Priority(1)
@ApplicationScoped
public class FakeTriageAssistant implements TriageAssistant {

    @Override
    public TriageAnswer triage(String title, String description, String categories, String teams) {
        return new TriageAnswer("NETWORK", "HIGH", "network", "The VPN does not connect.");
    }
}
