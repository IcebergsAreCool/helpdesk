package com.example.helpdesk.servicelevels.application;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.servicelevels.domain.ContractTerms;
import java.util.Optional;

/** The module's local copy of the contracts, kept up to date from ContractChanged events. */
public interface ContractTermsCopies {
    Optional<ContractTerms> termsOf(CustomerId customer);
    /** Stores the terms, unless the copy already holds newer ones. */
    void record(ContractTerms terms);
}
