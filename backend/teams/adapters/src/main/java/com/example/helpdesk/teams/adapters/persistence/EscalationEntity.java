package com.example.helpdesk.teams.adapters.persistence;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "escalations")
public class EscalationEntity extends PanacheEntityBase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;
    @Column(name = "ticket_id") public UUID ticketId;
    @Column(name = "team_id") public String teamId;
    @Column(name = "agent_id") public String agentId;
    public String deadline;
    public boolean missed;
    @Column(name = "occurred_at") public Instant occurredAt;
}
