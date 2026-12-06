package com.example.helpdesk.tickets.adapters.persistence;

import com.example.helpdesk.kernel.CustomerId;
import com.example.helpdesk.kernel.TeamId;
import com.example.helpdesk.kernel.UserId;
import com.example.helpdesk.tickets.application.TeamMemberships;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.persistence.EntityManager;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** The local copy of the teams' members and customers, from {@code TeamMembershipChanged} events. */
@ApplicationScoped
class JpaTeamMemberships implements TeamMemberships {

    @Override
    public Set<TeamId> teamsOf(UserId user) {
        return strings(em().createNativeQuery("select team_id from team_members where user_id = ?1", String.class)
                .setParameter(1, user.value())
                .getResultList());
    }

    @Override
    public Set<TeamId> teamsServing(CustomerId customer) {
        return strings(em().createNativeQuery("""
                        select t.team_id from teams t
                         where not exists (select 1 from team_customers c where c.team_id = t.team_id)
                            or exists (select 1 from team_customers c
                                        where c.team_id = t.team_id and c.customer_id = ?1)""", String.class)
                .setParameter(1, customer.value())
                .getResultList());
    }

    @Override
    public void record(TeamId team, Set<UserId> members, Set<CustomerId> customers, Instant changedAt) {
        var changed = em().createNativeQuery("""
                        insert into teams (team_id, changed_at) values (?1, ?2)
                        on conflict (team_id) do update set changed_at = excluded.changed_at
                         where teams.changed_at < excluded.changed_at""")
                .setParameter(1, team.value())
                .setParameter(2, Timestamp.from(changedAt))
                .executeUpdate();
        if (changed == 0) {
            return;   // the copy already holds a newer state
        }
        em().createNativeQuery("delete from team_members where team_id = ?1").setParameter(1, team.value()).executeUpdate();
        em().createNativeQuery("delete from team_customers where team_id = ?1").setParameter(1, team.value()).executeUpdate();
        for (var member : members) {
            em().createNativeQuery("insert into team_members (team_id, user_id) values (?1, ?2)")
                    .setParameter(1, team.value()).setParameter(2, member.value()).executeUpdate();
        }
        for (var customer : customers) {
            em().createNativeQuery("insert into team_customers (team_id, customer_id) values (?1, ?2)")
                    .setParameter(1, team.value()).setParameter(2, customer.value()).executeUpdate();
        }
    }

    private static EntityManager em() {
        return TicketEntity.getEntityManager();
    }

    private static Set<TeamId> strings(List<?> rows) {
        return rows.stream().map(row -> new TeamId((String) row)).collect(Collectors.toSet());
    }
}
