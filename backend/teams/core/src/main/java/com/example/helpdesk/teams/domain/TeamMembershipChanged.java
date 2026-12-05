package com.example.helpdesk.teams.domain;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TeamId;
import java.time.Instant;
import java.util.Set;

/** A team's members or customers changed. Carries the whole new state, so readers need no history. */
public record TeamMembershipChanged(TeamId team, Set<AgentId> members, Set<CustomerId> customers,
                                    Instant changedAt) implements TeamEvent {
}
