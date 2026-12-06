package com.example.helpdesk.servicelevels.adapters.persistence;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

/** The local copy of a customer's support hours and targets, from {@code ContractChanged} events. */
@Entity
@Table(name = "contract_terms")
public class ContractTermsEntity extends PanacheEntityBase {

    @Id
    @Column(name = "customer_id")
    public String customerId;
    public String zone;
    public LocalTime opens;
    public LocalTime closes;
    @Column(name = "working_days")
    @JdbcTypeCode(SqlTypes.ARRAY)
    public List<String> workingDays = new ArrayList<>();
    @JdbcTypeCode(SqlTypes.ARRAY)
    public List<LocalDate> holidays = new ArrayList<>();
    @JdbcTypeCode(SqlTypes.JSON)
    public Map<String, Map<String, String>> targets;
    @Column(name = "changed_at") public Instant changedAt;
}
