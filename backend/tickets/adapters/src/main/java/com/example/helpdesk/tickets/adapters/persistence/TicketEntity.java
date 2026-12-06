package com.example.helpdesk.tickets.adapters.persistence;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/** The table {@code tickets}. Not a model: no behavior, and only this package uses it. */
@Entity
@Table(name = "tickets")
public class TicketEntity extends PanacheEntityBase {

    @Id
    public UUID id;
    public String number;
    @Column(name = "customer_id") public String customerId;
    @Column(name = "reporter_id") public String reporterId;
    public String title;
    public String description;
    public String category;
    public String priority;
    public String state;
    @Column(name = "team_id") public String teamId;
    @Column(name = "agent_id") public String agentId;
    @Column(name = "waiting_since") public Instant waitingSince;
    @Column(name = "resolved_at") public Instant resolvedAt;
    public String solution;
    @Column(name = "closed_at") public Instant closedAt;
    @Column(name = "created_at") public Instant createdAt;

    @Version
    public long version;

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    public List<CommentEntity> comments = new ArrayList<>();

    @OneToMany(mappedBy = "ticket", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    public List<AttachmentEntity> attachments = new ArrayList<>();
}
