package com.example.helpdesk.teams.adapters.dev;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.Channel;
import com.example.helpdesk.kernel.Permission;
import com.example.helpdesk.kernel.UserId;
import com.example.helpdesk.teams.application.MaintainTeams;
import com.example.helpdesk.teams.application.MaintainTeams.SaveTeamCommand;
import io.quarkus.arc.profile.IfBuildProfile;
import io.quarkus.runtime.StartupEvent;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.enterprise.event.Observes;
import java.util.Optional;
import java.util.Set;
import org.jboss.logging.Logger;

/**
 * Creates three teams when the application starts in development mode, with
 * the agent and the team lead of the development realm as members.
 */
@IfBuildProfile("dev")
@ApplicationScoped
class DevTeams {

    private static final Logger LOG = Logger.getLogger(DevTeams.class);

    void seed(@Observes StartupEvent event, MaintainTeams teams) {
        var actor = new Actor(new UserId("dev-data"), Optional.empty(), Set.of(Permission.MAINTAIN_TEAMS),
                Set.of(), Channel.JOB, Optional.empty());
        if (!teams.list(actor).isEmpty()) {
            return;
        }
        teams.save(new SaveTeamCommand("first-level", "First-level support", Set.of("account", "other"),
                Set.of("agent-0815"), Set.of()), actor);
        teams.save(new SaveTeamCommand("network", "Network", Set.of("network", "outage"),
                Set.of("agent-0815", "lead-network"), Set.of()), actor);
        teams.save(new SaveTeamCommand("workplace", "Workplace", Set.of("hardware", "software"),
                Set.of("lead-network"), Set.of()), actor);
        LOG.info("Created the development teams first-level, network, and workplace");
    }
}
