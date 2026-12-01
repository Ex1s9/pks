package ru.mirea.accesscontrol.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "person")
public class Person {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "organizational_role_id", nullable = false)
    private OrganizationalRole organizationalRole;

    @Column(name = "first_name", nullable = false, length = 50)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 50)
    private String lastName;

    @Column(name = "middle_name", length = 50)
    private String middleName;

    public Person() {
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public OrganizationalRole getOrganizationalRole() { return organizationalRole; }
    public void setOrganizationalRole(OrganizationalRole organizationalRole) { this.organizationalRole = organizationalRole; }
    public String getFirstName() { return firstName; }
    public void setFirstName(String firstName) { this.firstName = firstName; }
    public String getLastName() { return lastName; }
    public void setLastName(String lastName) { this.lastName = lastName; }
    public String getMiddleName() { return middleName; }
    public void setMiddleName(String middleName) { this.middleName = middleName; }
}
