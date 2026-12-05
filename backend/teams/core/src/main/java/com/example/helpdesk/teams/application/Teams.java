package com.example.helpdesk.teams.application;

import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.teams.domain.Team;
import java.util.List;
import java.util.Optional;

public interface Teams {
    List<Team> all();
    Optional<Team> byId(TeamId id);
    void save(Team team);
}
