package com.example.helpdesk.tickets.adapters.persistence;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "attachments")
public class AttachmentEntity extends PanacheEntityBase {

    @Id
    @Column(name = "storage_key")
    public String key;
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_id")
    public TicketEntity ticket;
    public int position;
    public String name;
    @Column(name = "content_type") public String type;
    public long size;
    public String sha256;
    @Column(name = "added_by") public String addedBy;
    @Column(name = "added_at") public Instant addedAt;
}
