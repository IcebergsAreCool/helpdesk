package com.example.helpdesk.servicelevels.application;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.servicelevels.domain.ContractTerms;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

public final class InMemoryContractTerms implements ContractTermsCopies {

    private final Map<CustomerId, ContractTerms> copies = new HashMap<>();

    @Override
    public Optional<ContractTerms> termsOf(CustomerId customer) {
        return Optional.ofNullable(copies.get(customer));
    }

    @Override
    public void record(ContractTerms terms) {
        var current = copies.get(terms.customer());
        if (current == null || terms.changedAt().isAfter(current.changedAt())) {
            copies.put(terms.customer(), terms);
        }
    }
}
