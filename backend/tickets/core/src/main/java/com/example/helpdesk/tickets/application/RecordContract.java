package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.tickets.domain.ContractLevel;
import java.time.Instant;

/** Keeps the local copy of a customer's contract level up to date. Started by ContractChanged. */
public interface RecordContract {
    void record(CustomerId customer, ContractLevel level, Instant changedAt, Actor actor);
}
