package com.example.helpdesk.tickets.adapters.rest;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.Channel;
import com.example.helpdesk.platform.security.TokenActors;
import com.example.helpdesk.tickets.application.TeamMemberships;
import jakarta.enterprise.context.RequestScoped;

/**
 * The actor of the current request, with the user's teams from the Tickets
 * module's copy of the memberships. The teams are business data of the Teams
 * module, not part of the token.
 */
@RequestScoped
public class TicketActors {

    private final TokenActors tokens;
    private final TeamMemberships memberships;

    TicketActors(TokenActors tokens, TeamMemberships memberships) {
        this.tokens = tokens;
        this.memberships = memberships;
    }

    public Actor current(Channel channel) {
        return tokens.current(channel, memberships.teamsOf(tokens.user()));
    }
}
