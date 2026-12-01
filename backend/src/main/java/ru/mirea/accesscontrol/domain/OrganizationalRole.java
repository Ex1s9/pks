package ru.mirea.accesscontrol.domain;

import jakarta.persistence.*;
import java.util.LinkedHashSet;
import java.util.Set;

@Entity
@Table(name = "organizational_role")
public class OrganizationalRole {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true, length = 100)
    private String name;

    @ManyToMany
    @JoinTable(name = "role_zone",
            joinColumns = @JoinColumn(name = "organizational_role_id"),
            inverseJoinColumns = @JoinColumn(name = "zone_id"))
    private Set<Zone> zones = new LinkedHashSet<>();

    public OrganizationalRole() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public Set<Zone> getZones() { return zones; }
    public void setZones(Set<Zone> zones) { this.zones = zones; }
}
