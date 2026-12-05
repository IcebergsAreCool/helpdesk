package com.example.helpdesk.tickets.domain;

/**
 * What a model proposes for a ticket, as plain strings: a proposal is not yet
 * valid, and the type says so. {@link TriageCheck} turns it into a suggestion.
 */
public record TriageProposal(String category, String priority, String team, String summary) {

    public static TriageProposal none() {
        return new TriageProposal(null, null, null, null);
    }
}
