package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.tickets.domain.ContractLevel;
import java.time.Instant;
import java.util.HashMap;
import java.util.Map;

public final class InMemoryCustomerContracts implements CustomerContracts {

    private record Copy(ContractLevel level, Instant changedAt) {}

    private final Map<CustomerId, Copy> copies = new HashMap<>();

    public InMemoryCustomerContracts with(String customer, ContractLevel level) {
        record(new CustomerId(customer), level, Instant.EPOCH);
        return this;
    }

    @Override
    public ContractLevel levelOf(CustomerId customer) {
        var copy = copies.get(customer);
        return copy == null ? ContractLevel.BASIC : copy.level();
    }

    @Override
    public void record(CustomerId customer, ContractLevel level, Instant changedAt) {
        var current = copies.get(customer);
        if (current == null || changedAt.isAfter(current.changedAt())) {
            copies.put(customer, new Copy(level, changedAt));
        }
    }
}
