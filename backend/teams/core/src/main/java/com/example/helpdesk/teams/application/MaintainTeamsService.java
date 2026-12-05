package com.example.helpdesk.teams.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.Permission;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.UnitOfWork;
import com.example.helpdesk.kernel.Values;
import com.example.helpdesk.kernel.Violation;
import com.example.helpdesk.teams.domain.Skill;
import com.example.helpdesk.teams.domain.Team;
import com.example.helpdesk.teams.domain.TeamMembershipChanged;
import java.time.Clock;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

public final class MaintainTeamsService implements MaintainTeams {

    private final Teams teams;
    private final TeamEvents events;
    private final UnitOfWork unitOfWork;
    private final Clock clock;

    public MaintainTeamsService(Teams teams, TeamEvents events, UnitOfWork unitOfWork, Clock clock) {
        this.teams = teams;
        this.events = events;
        this.unitOfWork = unitOfWork;
        this.clock = clock;
    }

    @Override
    public List<Team> list(Actor actor) {
        if (!actor.isStaff()) {
            return List.of();   // customers do not see the helpdesk's organization
        }
        return unitOfWork.inTransaction(teams::all);
    }

    @Override
    public SaveTeamOutcome save(SaveTeamCommand command, Actor actor) {
        if (!actor.may(Permission.MAINTAIN_TEAMS)) {
            return new SaveTeamOutcome.NotAllowed("Only a team administrator may change teams.");
        }
        var violations = new ArrayList<Violation>();
        var id = Values.parse("id", command.id(), TeamId::new, violations);
        var skills = all("skills", command.skills(), Skill::new, violations);
        var members = all("members", command.members(), AgentId::new, violations);
        var customers = all("customers", command.customers(), CustomerId::new, violations);
        var name = Optional.ofNullable(command.name()).filter(n -> !n.isBlank() && n.strip().length() <= 100);
        if (name.isEmpty()) {
            violations.add(new Violation("name", "name.length", "A team's name has between 1 and 100 characters."));
        }
        if (!violations.isEmpty()) {
            return new SaveTeamOutcome.Rejected(List.copyOf(violations));
        }
        var team = new Team(id.orElseThrow(), name.orElseThrow(), skills, members, customers);
        return unitOfWork.inTransaction(() -> {
            var before = teams.byId(team.id());
            teams.save(team);
            var membershipChanged = before.map(old -> !old.members().equals(team.members())
                    || !old.customers().equals(team.customers())).orElse(true);
            if (membershipChanged) {
                events.publish(List.of(new TeamMembershipChanged(team.id(), team.members(), team.customers(),
                        clock.instant())));
            }
            return new SaveTeamOutcome.Saved(team);
        });
    }

    private static <T> Set<T> all(String field, Collection<String> inputs, Function<String, T> parser,
                                  List<Violation> violations) {
        if (inputs == null) {
            return Set.of();
        }
        return inputs.stream()
                .map(input -> Values.parse(field, input, parser, violations))
                .flatMap(Optional::stream)
                .collect(Collectors.toSet());
    }
}
