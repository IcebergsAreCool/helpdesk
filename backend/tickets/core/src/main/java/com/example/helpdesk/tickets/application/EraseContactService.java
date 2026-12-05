package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.kernel.UserId;

public final class EraseContactService implements EraseContact {

    private final PersonalData personalData;
    private final SimilarTickets similarTickets;
    private final UnitOfWork unitOfWork;

    public EraseContactService(PersonalData personalData, SimilarTickets similarTickets, UnitOfWork unitOfWork) {
        this.personalData = personalData;
        this.similarTickets = similarTickets;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public void erase(UserId contact, Actor actor) {
        unitOfWork.inTransaction(() -> {
            var affected = personalData.eraseContact(contact);
            similarTickets.forget(affected);
            return null;
        });
    }
}
