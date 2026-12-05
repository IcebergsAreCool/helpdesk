package com.example.helpdesk.kernel;

import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Who is acting, with what rights, and through which way in. Every use case
 * receives one. The adapters build it from a token or an event; the core
 * never sees a token.
 */
public record Actor(
        UserId user,
        Optional<CustomerId> organization,   // set for customer contacts and partner systems
        Set<Permission> permissions,
        Set<TeamId> teams,
        Channel channel,                     // WEB, PARTNER_API, MCP, EVENT, JOB
        Optional<ClientId> actingClient) {   // the AI agent or partner system

    public Actor {
        Objects.requireNonNull(user, "user");
        Objects.requireNonNull(organization, "organization");
        permissions = Set.copyOf(permissions);
        teams = Set.copyOf(teams);
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(actingClient, "actingClient");
    }

    /** The actor for a use case that reacts to an event of another module. */
    public static Actor forEvent(String module) {
        return new Actor(new UserId("module:" + module), Optional.empty(), Set.of(), Set.of(),
                Channel.EVENT, Optional.empty());
    }

    /** The actor for a scheduled job of the application. */
    public static Actor forJob(String job) {
        return new Actor(new UserId("job:" + job), Optional.empty(), Set.of(), Set.of(),
                Channel.JOB, Optional.empty());
    }

    public boolean may(Permission permission) {
        return permissions.contains(permission);
    }

    /** Staff of the helpdesk belong to no customer organization. */
    public boolean isStaff() {
        return organization.isEmpty();
    }

    public AgentId asAgent() {
        return new AgentId(user.value());
    }
}
