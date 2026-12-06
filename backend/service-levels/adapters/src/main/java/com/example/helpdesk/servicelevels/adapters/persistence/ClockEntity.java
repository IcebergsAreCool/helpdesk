package com.example.helpdesk.servicelevels.adapters.persistence;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "clocks")
public class ClockEntity extends PanacheEntityBase {

    @Id
    @Column(name = "ticket_id")
    public UUID ticketId;
    @Column(name = "customer_id") public String customerId;
    public String priority;
    @Column(name = "started_at") public Instant startedAt;
    @JdbcTypeCode(SqlTypes.JSON)
    public List<PauseRow> pauses = new ArrayList<>();
    @Column(name = "responded_at") public Instant respondedAt;
    @Column(name = "stopped_at") public Instant stoppedAt;
    @JdbcTypeCode(SqlTypes.ARRAY)
    public List<String> reported = new ArrayList<>();
    @Version
    public long version;

    /** One pause; {@code until} is null while it lasts. */
    public record PauseRow(Instant from, Instant until) {}
}
