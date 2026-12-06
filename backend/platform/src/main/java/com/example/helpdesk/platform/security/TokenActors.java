package com.example.helpdesk.platform.security;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.Channel;
import com.example.helpdesk.kernel.ClientId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.Permission;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.UserId;
import io.quarkus.security.identity.SecurityIdentity;
import jakarta.enterprise.context.RequestScoped;
import java.util.Optional;
import java.util.Set;
import org.eclipse.microprofile.jwt.JsonWebToken;

/**
 * Builds the parts of the actor that every module needs from the token. Each
 * module adds the user's teams from its own copy of the memberships.
 */
@RequestScoped
public class TokenActors {

    /** The client ID of the helpdesk itself: requests of the web app have no acting client. */
    static final String OWN_CLIENT = "helpdesk";

    private final SecurityIdentity identity;

    TokenActors(SecurityIdentity identity) {
        this.identity = identity;
    }

    public UserId user() {
        return new UserId(identity.getPrincipal().getName());
    }

    public Actor current(Channel channel, Set<TeamId> teams) {
        return new Actor(
                user(),
                claim("organization").map(CustomerId::new),
                Permission.fromRoles(identity.getRoles()),
                teams,
                channel,
                claim("azp").filter(client -> !client.equals(OWN_CLIENT)).map(ClientId::new));
    }

    /** A user's display name, for the web app's header. Never logged. */
    public Optional<String> name() {
        return claim("name").or(() -> claim("preferred_username"));
    }

    public Optional<String> organization() {
        return claim("organization");
    }

    private Optional<String> claim(String name) {
        if (identity.getPrincipal() instanceof JsonWebToken token) {
            return Optional.ofNullable(token.<Object>getClaim(name)).map(Object::toString);
        }
        return Optional.empty();
    }
}
