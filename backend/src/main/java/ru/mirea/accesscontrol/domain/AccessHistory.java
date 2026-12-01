package ru.mirea.accesscontrol.domain;

import jakarta.persistence.*;
import java.time.LocalDate;

@Entity
@Table(name = "access_history")
public class AccessHistory {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "person_id", nullable = false)
    private Person person;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "zone_id", nullable = false)
    private Zone zone;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "request_id")
    private AccessRequest request;

    @Column(name = "granted_at", nullable = false)
    private LocalDate grantedAt;

    @Column(name = "expires_at")
    private LocalDate expiresAt;

    @Column(name = "revoked_at")
    private LocalDate revokedAt;

    protected AccessHistory() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Person getPerson() { return person; }
    public void setPerson(Person person) { this.person = person; }
    public Zone getZone() { return zone; }
    public void setZone(Zone zone) { this.zone = zone; }
    public AccessRequest getRequest() { return request; }
    public void setRequest(AccessRequest request) { this.request = request; }
    public LocalDate getGrantedAt() { return grantedAt; }
    public void setGrantedAt(LocalDate grantedAt) { this.grantedAt = grantedAt; }
    public LocalDate getExpiresAt() { return expiresAt; }
    public void setExpiresAt(LocalDate expiresAt) { this.expiresAt = expiresAt; }
    public LocalDate getRevokedAt() { return revokedAt; }
    public void setRevokedAt(LocalDate revokedAt) { this.revokedAt = revokedAt; }
}
