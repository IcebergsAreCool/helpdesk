package com.example.helpdesk.customers.adapters.persistence;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "customers")
public class CustomerEntity extends PanacheEntityBase {

    @Id
    public String id;
    public String name;
    public String level;
    public String zone;
    public LocalTime opens;
    public LocalTime closes;
    @Column(name = "working_days")
    @JdbcTypeCode(SqlTypes.ARRAY)
    public List<String> workingDays = new ArrayList<>();
    @JdbcTypeCode(SqlTypes.ARRAY)
    public List<LocalDate> holidays = new ArrayList<>();
    /** Response and resolution targets per priority, as ISO-8601 durations. */
    @JdbcTypeCode(SqlTypes.JSON)
    public Map<String, Map<String, String>> targets;

    @Version
    public long version;

    @OneToMany(mappedBy = "customer", cascade = CascadeType.ALL, orphanRemoval = true)
    @OrderBy("position")
    public List<ContactEntity> contacts = new ArrayList<>();
}
