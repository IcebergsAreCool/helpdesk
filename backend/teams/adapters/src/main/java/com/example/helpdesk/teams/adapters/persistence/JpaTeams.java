package com.example.helpdesk.teams.adapters.persistence;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.teams.application.Teams;
import com.example.helpdesk.teams.domain.Skill;
import com.example.helpdesk.teams.domain.Team;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@ApplicationScoped
class JpaTeams implements Teams {

    @Override
    public List<Team> all() {
        return TeamEntity.<TeamEntity>listAll(Sort.by("name")).stream().map(JpaTeams::toDomain).toList();
    }

    @Override
    public Optional<Team> byId(TeamId id) {
        return TeamEntity.<TeamEntity>findByIdOptional(id.value()).map(JpaTeams::toDomain);
    }

    @Override
    public void save(Team team) {
        TeamEntity entity = TeamEntity.findById(team.id().value());
        if (entity == null) {
            entity = new TeamEntity();
            entity.id = team.id().value();
        }
        entity.name = team.name();
        entity.skills = sorted(team.skills().stream().map(Skill::name).toList());
        entity.members = sorted(team.members().stream().map(AgentId::value).toList());
        entity.customers = sorted(team.customers().stream().map(CustomerId::value).toList());
        // Only now: Hibernate inserts the state the entity has when it is persisted.
        if (!entity.isPersistent()) {
            entity.persist();
        }
    }

    private static List<String> sorted(List<String> values) {
        var list = new ArrayList<>(values);
        list.sort(null);
        return list;
    }

    private static Team toDomain(TeamEntity e) {
        return new Team(new TeamId(e.id), e.name,
                e.skills.stream().map(Skill::new).collect(Collectors.toSet()),
                e.members.stream().map(AgentId::new).collect(Collectors.toSet()),
                e.customers.stream().map(CustomerId::new).collect(Collectors.toSet()));
    }
}
