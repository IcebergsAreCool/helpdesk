package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.UserId;
import java.time.Instant;
import java.util.Set;

/** Keeps the local copy of a team up to date. Started by TeamMembershipChanged. */
public interface RecordTeamMembership {
    void record(TeamId team, Set<UserId> members, Set<CustomerId> customers, Instant changedAt, Actor actor);
}
