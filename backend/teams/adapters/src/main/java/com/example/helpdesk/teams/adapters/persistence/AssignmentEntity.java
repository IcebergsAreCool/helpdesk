package com.example.helpdesk.teams.adapters.persistence;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.util.UUID;

@Entity
@Table(name = "assignments")
public class AssignmentEntity extends PanacheEntityBase {

    @Id
    @Column(name = "ticket_id")
    public UUID ticketId;
    @Column(name = "customer_id") public String customerId;
    public String category;
    @Column(name = "team_id") public String teamId;
    @Column(name = "agent_id") public String agentId;
    public boolean open;
}
