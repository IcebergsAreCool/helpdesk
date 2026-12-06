package com.example.helpdesk.tickets.adapters.persistence;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

/** The local copy of a ticket's service level, from the Service levels module's warnings. */
@Entity
@Table(name = "service_level_statuses")
public class ServiceLevelStatusEntity extends PanacheEntityBase {

    @Id
    @Column(name = "ticket_id")
    public UUID ticketId;
    public String status;
    @Column(name = "changed_at") public Instant changedAt;
}
