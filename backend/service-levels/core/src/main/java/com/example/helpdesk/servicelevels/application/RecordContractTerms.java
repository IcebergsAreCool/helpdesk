package com.example.helpdesk.servicelevels.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.servicelevels.domain.ContractTerms;

/** Keeps the local copy of a contract's calendar and targets up to date. Started by ContractChanged. */
public interface RecordContractTerms {
    void record(ContractTerms terms, Actor actor);
}
