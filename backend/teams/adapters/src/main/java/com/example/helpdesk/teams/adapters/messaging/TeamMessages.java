package com.example.helpdesk.teams.adapters.messaging;

import java.util.List;
import java.util.UUID;

/** The message formats of the topic {@code helpdesk.teams}, version 1. */
final class TeamMessages {

    private TeamMessages() {}

    record TicketAssignedV1(UUID ticketId, String teamId, String agentId) {}

    /** {@code customers} is empty if the team serves all customers. */
    record TeamMembershipChangedV1(String teamId, List<String> members, List<String> customers) {}
}
