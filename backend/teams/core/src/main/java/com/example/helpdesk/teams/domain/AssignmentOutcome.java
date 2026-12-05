package com.example.helpdesk.teams.domain;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.TeamId;

/** Both are normal business outcomes, not errors. */
public sealed interface AssignmentOutcome {
    record AssignedTo(TeamId team, AgentId agent) implements AssignmentOutcome {}
    record NoAgentAvailable(TeamId team) implements AssignmentOutcome {}
}
