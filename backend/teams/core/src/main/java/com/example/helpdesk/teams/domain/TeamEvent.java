package com.example.helpdesk.teams.domain;

public sealed interface TeamEvent permits TicketAssigned, TeamMembershipChanged {
}
