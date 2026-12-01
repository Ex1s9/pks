package ru.mirea.accesscontrol.domain;

import jakarta.persistence.*;

@Entity
@Table(name = "api_role")
public class ApiRole {
    @Id
    @Enumerated(EnumType.STRING)
    @Column(name = "name", length = 32)
    private ApiRoleName name;

    public ApiRole() {
    }

    public ApiRoleName getName() { return name; }
    public void setName(ApiRoleName name) { this.name = name; }
}
