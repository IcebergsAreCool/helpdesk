package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.tickets.domain.ContractLevel;
import java.time.Instant;

/** The module's local copy of the customers' contracts, kept up to date from ContractChanged events. */
public interface CustomerContracts {

    /** The level of the customer's contract; the most restrictive level if the copy does not know the customer. */
    ContractLevel levelOf(CustomerId customer);

    /** Stores the level, unless the copy already holds a newer one. */
    void record(CustomerId customer, ContractLevel level, Instant changedAt);
}
