package com.example.helpdesk.tickets.application;

import com.example.helpdesk.tickets.domain.TriageProposal;

/** Asks a model to propose a category, priority, and team for a ticket. */
public interface TriageAdvisor {
    TriageProposal propose(TriageRequest request);
}
