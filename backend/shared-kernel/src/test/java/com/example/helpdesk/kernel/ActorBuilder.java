package com.example.helpdesk.kernel;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

/** Builds actors for tests, with the permissions of the job roles in Keycloak. */
public final class ActorBuilder {

    private final UserId user;
    private Optional<CustomerId> organization = Optional.empty();
    private final Set<Permission> permissions = EnumSet.noneOf(Permission.class);
    private final Set<TeamId> teams = new HashSet<>();
    private Channel channel = Channel.WEB;
    private Optional<ClientId> actingClient = Optional.empty();

    private ActorBuilder(String user) {
        this.user = new UserId(user);
    }

    /** A support agent: may read, comment on, and resolve tickets, and review suggestions. */
    public static ActorBuilder anAgent(String user) {
        return new ActorBuilder(user).with(Permission.READ_TICKETS, Permission.COMMENT_ON_TICKETS,
                Permission.RESOLVE_TICKETS, Permission.REVIEW_SUGGESTIONS);
    }

    /** A team lead: a support agent who may also reassign and prioritize tickets. */
    public static ActorBuilder aTeamLead(String user) {
        return anAgent(user).with(Permission.REASSIGN_TICKETS, Permission.PRIORITIZE_TICKETS);
    }

    /** A contact of a customer organization: may open, read, comment on, and reopen its tickets. */
    public static ActorBuilder aContact(String user, String organization) {
        return new ActorBuilder(user).of(organization).with(Permission.CREATE_TICKETS,
                Permission.READ_TICKETS, Permission.COMMENT_ON_TICKETS, Permission.REOPEN_TICKETS);
    }

    /** A person or system without any permission. */
    public static ActorBuilder someone(String user) {
        return new ActorBuilder(user);
    }

    public ActorBuilder of(String organization) {
        this.organization = Optional.of(new CustomerId(organization));
        return this;
    }

    public ActorBuilder inTeam(String team) {
        teams.add(new TeamId(team));
        return this;
    }

    public ActorBuilder with(Permission... added) {
        permissions.addAll(Set.of(added));
        return this;
    }

    public ActorBuilder without(Permission removed) {
        permissions.remove(removed);
        return this;
    }

    public ActorBuilder through(Channel channel, String client) {
        this.channel = channel;
        this.actingClient = Optional.of(new ClientId(client));
        return this;
    }

    public Actor build() {
        return new Actor(user, organization, permissions, teams, channel, actingClient);
    }
}
