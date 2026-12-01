package ru.mirea.accesscontrol.config;

import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.accesscontrol.domain.Account;
import ru.mirea.accesscontrol.domain.ApiRole;
import ru.mirea.accesscontrol.domain.ApiRoleName;
import ru.mirea.accesscontrol.domain.OrganizationalRole;
import ru.mirea.accesscontrol.domain.Person;
import ru.mirea.accesscontrol.repository.AccountRepository;
import ru.mirea.accesscontrol.repository.ApiRoleRepository;
import ru.mirea.accesscontrol.repository.OrganizationalRoleRepository;
import ru.mirea.accesscontrol.repository.PersonRepository;

@Component
public class BootstrapAdminInitializer implements ApplicationRunner {
    private final AccountRepository accounts;
    private final ApiRoleRepository apiRoles;
    private final OrganizationalRoleRepository organizationalRoles;
    private final PersonRepository people;
    private final PasswordEncoder passwordEncoder;
    private final String email;
    private final String name;
    private final String password;

    public BootstrapAdminInitializer(
            AccountRepository accounts,
            ApiRoleRepository apiRoles,
            OrganizationalRoleRepository organizationalRoles,
            PersonRepository people,
            PasswordEncoder passwordEncoder,
            @Value("${app.bootstrap.email:}") String email,
            @Value("${app.bootstrap.name:}") String name,
            @Value("${app.bootstrap.password:}") String password) {
        this.accounts = accounts;
        this.apiRoles = apiRoles;
        this.organizationalRoles = organizationalRoles;
        this.people = people;
        this.passwordEncoder = passwordEncoder;
        this.email = email;
        this.name = name;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (email.isBlank() || name.isBlank() || password.isBlank()
                || accounts.findByEmailIgnoreCase(email).isPresent()) {
            return;
        }
        OrganizationalRole organizationalRole = organizationalRoles
                .findByNameIgnoreCase("Administrator").orElseGet(() -> {
                    OrganizationalRole role = new OrganizationalRole();
                    role.setName("Administrator");
                    return organizationalRoles.save(role);
                });
        String[] parts = name.trim().split("\\s+", 2);
        Person person = new Person();
        person.setFirstName(parts[0]);
        person.setLastName(parts.length == 2 ? parts[1] : "Administrator");
        person.setOrganizationalRole(organizationalRole);
        people.save(person);

        ApiRole apiRole = apiRoles.findById(ApiRoleName.ADMINISTRATOR).orElseGet(() -> {
            ApiRole role = new ApiRole();
            role.setName(ApiRoleName.ADMINISTRATOR);
            return apiRoles.save(role);
        });
        Account account = new Account();
        account.setPerson(person);
        account.setEmail(email.trim().toLowerCase());
        account.setPasswordHash(passwordEncoder.encode(password));
        account.setEnabled(true);
        account.setPasswordChangeRequired(true);
        account.setRoles(Set.of(apiRole));
        accounts.save(account);
    }
}
