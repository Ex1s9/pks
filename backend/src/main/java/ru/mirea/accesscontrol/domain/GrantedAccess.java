package ru.mirea.accesscontrol.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "granted_access",
        uniqueConstraints = @UniqueConstraint(columnNames = {"zone_id", "request_id"}))
public class GrantedAccess {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "zone_id", nullable = false)
    private Zone zone;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "request_id", nullable = false)
    private AccessRequest request;

    @Column(name = "expires_at")
    private LocalDate expiresAt;

    protected GrantedAccess() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Zone getZone() { return zone; }
    public void setZone(Zone zone) { this.zone = zone; }
    public AccessRequest getRequest() { return request; }
    public void setRequest(AccessRequest request) { this.request = request; }
    public LocalDate getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDate expiresAt) { this.expiresAt = expiresAt; }
}
