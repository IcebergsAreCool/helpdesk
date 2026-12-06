package com.example.helpdesk.tickets.adapters.persistence;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "triage_suggestions")
public class TriageSuggestionEntity extends PanacheEntityBase {

    @Id
    @Column(name = "ticket_id")
    public UUID ticketId;
    public String category;
    public String priority;
    @Column(name = "team_id") public String teamId;
    public String summary;
    @Column(name = "category_decision") public String categoryDecision;
    @Column(name = "priority_decision") public String priorityDecision;
    @Column(name = "team_decision") public String teamDecision;
    @Column(name = "reviewed_by") public String reviewedBy;
    @Column(name = "reviewed_at") public Instant reviewedAt;
}
