package com.example.helpdesk.servicelevels.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.servicelevels.domain.ContractTerms;

public final class RecordContractTermsService implements RecordContractTerms {

    private final ContractTermsCopies copies;
    private final UnitOfWork unitOfWork;

    public RecordContractTermsService(ContractTermsCopies copies, UnitOfWork unitOfWork) {
        this.copies = copies;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public void record(ContractTerms terms, Actor actor) {
        unitOfWork.inTransaction(() -> {
            copies.record(terms);
            return null;
        });
    }
}
