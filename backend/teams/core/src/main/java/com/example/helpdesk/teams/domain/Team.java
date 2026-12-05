package com.example.helpdesk.teams.domain;

import com.example.helpdesk.kernel.AgentId;
import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.InvalidValue;
import com.example.helpdesk.kernel.TeamId;
import java.util.Objects;
import java.util.Set;

/**
 * A team of agents, with its skills and the customers it serves. An empty set
 * of customers means that the team serves all of them.
 */
public record Team(TeamId id, String name, Set<Skill> skills, Set<AgentId> members, Set<CustomerId> customers) {

    public Team {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(name, "name");
        name = name.strip();
        if (name.isEmpty() || name.length() > 100) {
            throw new InvalidValue("name.length", "A team's name has between 1 and 100 characters.");
        }
        skills = Set.copyOf(skills);
        members = Set.copyOf(members);
        customers = Set.copyOf(customers);
    }

    public boolean serves(CustomerId customer) {
        return customers.isEmpty() || customers.contains(customer);
    }

    public boolean has(Skill skill) {
        return skills.contains(skill);
    }
}
