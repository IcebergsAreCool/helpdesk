package com.example.helpdesk.tickets.application;

import com.example.helpdesk.tickets.domain.TriageProposal;
import java.util.ArrayList;
import java.util.List;

/** Returns a fixed proposal, as a model might, including one that a prompt injection produced. */
public final class FixedTriageAdvisor implements TriageAdvisor {

    private TriageProposal proposal = TriageProposal.none();
    private final List<TriageRequest> requests = new ArrayList<>();

    public FixedTriageAdvisor answering(TriageProposal proposal) {
        this.proposal = proposal;
        return this;
    }

    @Override
    public TriageProposal propose(TriageRequest request) {
        requests.add(request);
        return proposal;
    }

    public List<TriageRequest> requests() {
        return List.copyOf(requests);
    }
}
