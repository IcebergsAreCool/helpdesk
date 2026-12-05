package com.example.helpdesk.tickets.application;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.UserId;
import java.time.Instant;
import java.util.Set;

/** The module's local copy of the teams, kept up to date from TeamMembershipChanged events. */
public interface TeamMemberships {

    Set<TeamId> teamsOf(UserId user);

    Set<TeamId> teamsServing(CustomerId customer);

    /** Stores a team's members and customers (empty for all), unless the copy already holds a newer state. */
    void record(TeamId team, Set<UserId> members, Set<CustomerId> customers, Instant changedAt);
}
