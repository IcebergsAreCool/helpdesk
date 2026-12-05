package com.example.helpdesk.customers.domain;

import com.example.helpdesk.kernel.CustomerId;
import java.time.Instant;

/** Carries the whole contract: everything the other modules keep in their local copies. */
public record ContractChanged(CustomerId customer, Contract contract, Instant changedAt) implements CustomerEvent {
}
