package com.example.helpdesk.teams.adapters.persistence;

import io.quarkus.hibernate.orm.panache.PanacheEntityBase;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import java.util.ArrayList;
import java.util.List;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "teams")
public class TeamEntity extends PanacheEntityBase {

    @Id
    public String id;
    public String name;
    @JdbcTypeCode(SqlTypes.ARRAY)
    public List<String> skills = new ArrayList<>();
    @JdbcTypeCode(SqlTypes.ARRAY)
    public List<String> members = new ArrayList<>();
    @JdbcTypeCode(SqlTypes.ARRAY)
    public List<String> customers = new ArrayList<>();
    @Version
    public long version;
}
