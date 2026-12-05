package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.kernel.UserId;
import java.time.Instant;
import java.util.Set;

public final class RecordTeamMembershipService implements RecordTeamMembership {

    private final TeamMemberships memberships;
    private final UnitOfWork unitOfWork;

    public RecordTeamMembershipService(TeamMemberships memberships, UnitOfWork unitOfWork) {
        this.memberships = memberships;
        this.unitOfWork = unitOfWork;
    }

    @Override
    public void record(TeamId team, Set<UserId> members, Set<CustomerId> customers, Instant changedAt, Actor actor) {
        unitOfWork.inTransaction(() -> {
            memberships.record(team, members, customers, changedAt);
            return null;
        });
    }
}
