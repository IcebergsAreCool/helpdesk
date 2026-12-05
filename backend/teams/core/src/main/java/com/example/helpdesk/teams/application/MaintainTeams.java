package com.example.helpdesk.teams.application;

import com.example.helpdesk.kernel.Actor;
import com.example.helpdesk.kernel.Violation;
import com.example.helpdesk.teams.domain.Team;
import java.util.List;
import java.util.Set;

public interface MaintainTeams {

    List<Team> list(Actor actor);

    SaveTeamOutcome save(SaveTeamCommand command, Actor actor);

    record SaveTeamCommand(String id, String name, Set<String> skills, Set<String> members, Set<String> customers) {}

    sealed interface SaveTeamOutcome {
        record Saved(Team team) implements SaveTeamOutcome {}
        record NotAllowed(String reason) implements SaveTeamOutcome {}
        record Rejected(List<Violation> violations) implements SaveTeamOutcome {}
    }
}
