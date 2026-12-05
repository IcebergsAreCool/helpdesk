package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.tickets.domain.ContractLevel;
import java.time.Instant;

public final class RecordContractService implements RecordContract {

    private final CustomerContracts contracts;
    private final UnitOfWork unitOfWork;

    public RecordContractService(CustomerContracts contracts, UnitOfWork unitOfWork) {
        this.contracts = contracts;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public void record(CustomerId customer, ContractLevel level, Instant changedAt, Actor actor) {
        unitOfWork.inTransaction(() -> {
            contracts.record(customer, level, changedAt);
            return null;
        });
    }
}
