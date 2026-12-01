package ru.mirea.accesscontrol.config;

import java.util.LinkedHashSet;
import java.util.Set;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.accesscontrol.domain.AccessRequest;
import ru.mirea.accesscontrol.domain.Account;
import ru.mirea.accesscontrol.domain.ApiRole;
import ru.mirea.accesscontrol.domain.ApiRoleName;
import ru.mirea.accesscontrol.domain.OrganizationalRole;
import ru.mirea.accesscontrol.domain.Person;
import ru.mirea.accesscontrol.domain.RequestPriority;
import ru.mirea.accesscontrol.domain.RequestStatus;
import ru.mirea.accesscontrol.domain.Zone;
import ru.mirea.accesscontrol.domain.ZoneType;
import ru.mirea.accesscontrol.repository.AccessRequestRepository;
import ru.mirea.accesscontrol.repository.AccountRepository;
import ru.mirea.accesscontrol.repository.ApiRoleRepository;
import ru.mirea.accesscontrol.repository.OrganizationalRoleRepository;
import ru.mirea.accesscontrol.repository.PersonRepository;
import ru.mirea.accesscontrol.repository.ZoneRepository;

@Component
@ConditionalOnProperty(name = "app.demo-data-enabled", havingValue = "true", matchIfMissing = true)
public class DemoDataInitializer implements ApplicationRunner {
    private final AccountRepository accounts;
    private final ApiRoleRepository apiRoles;
    private final OrganizationalRoleRepository organizationalRoles;
    private final PersonRepository people;
    private final ZoneRepository zones;
    private final AccessRequestRepository requests;
    private final PasswordEncoder passwordEncoder;
    private final String viewerPassword;
    private final String operatorPassword;

    public DemoDataInitializer(
            AccountRepository accounts, ApiRoleRepository apiRoles,
            OrganizationalRoleRepository organizationalRoles, PersonRepository people,
            ZoneRepository zones, AccessRequestRepository requests, PasswordEncoder passwordEncoder,
            @Value("${app.demo.viewer-password:Viewer123!}") String viewerPassword,
            @Value("${app.demo.operator-password:Operator123!}") String operatorPassword) {
        this.accounts = accounts;
        this.apiRoles = apiRoles;
        this.organizationalRoles = organizationalRoles;
        this.people = people;
        this.zones = zones;
        this.requests = requests;
        this.passwordEncoder = passwordEncoder;
        this.viewerPassword = viewerPassword;
        this.operatorPassword = operatorPassword;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        ApiRole viewerRole = apiRole(ApiRoleName.VIEWER);
        ApiRole operatorRole = apiRole(ApiRoleName.OPERATOR);
        OrganizationalRole student = organizationalRole("Student");
        OrganizationalRole employee = organizationalRole("Employee");

        Account viewer = account("viewer@example.org", "Vera", "Viewer", student,
                viewerRole, viewerPassword);
        Account operator = account("operator@example.org", "Olga", "Operator", employee,
                operatorRole, operatorPassword);

        Zone publicZone = zone("Main lobby", ZoneType.PUBLIC);
        Zone classroom = zone("Lecture hall A-101", ZoneType.EDUCATIONAL);
        Zone laboratory = zone("Robotics laboratory", ZoneType.LABORATORY);
        zone("Server room", ZoneType.SERVICE);
        zone("Administration office", ZoneType.ADMINISTRATIVE);

        if (requests.count() == 0) {
            request("DEMO-001", "Access to lectures and public campus areas",
                    viewer.getPerson(), operator.getPerson(), RequestStatus.APPROVED,
                    RequestPriority.LOW, false, Set.of(publicZone, classroom), 90);
            request("DEMO-002", "Temporary access for laboratory project",
                    operator.getPerson(), viewer.getPerson(), RequestStatus.IN_PROGRESS,
                    RequestPriority.HIGH, true, Set.of(laboratory), 14);
        }
    }

    private ApiRole apiRole(ApiRoleName name) {
        ApiRole role = apiRoles.findById(name).orElse(null);
        if (role != null) {
            return role;
        }
        role = new ApiRole();
        role.setName(name);
        return apiRoles.save(role);
    }

    private OrganizationalRole organizationalRole(String name) {
        OrganizationalRole role = organizationalRoles.findByNameIgnoreCase(name).orElse(null);
        if (role != null) {
            return role;
        }
        role = new OrganizationalRole();
        role.setName(name);
        return organizationalRoles.save(role);
    }

    private Account account(
            String email, String firstName, String lastName, OrganizationalRole organizationalRole,
            ApiRole apiRole, String password) {
        Account account = accounts.findByEmailIgnoreCase(email).orElse(null);
        if (account != null) {
            return account;
        }
        Person person = new Person();
        person.setFirstName(firstName);
        person.setLastName(lastName);
        person.setOrganizationalRole(organizationalRole);
        people.save(person);
        account = new Account();
        account.setPerson(person);
        account.setEmail(email);
        account.setPasswordHash(passwordEncoder.encode(password));
        account.setEnabled(true);
        account.setPasswordChangeRequired(true);
        account.setRoles(Set.of(apiRole));
        return accounts.save(account);
    }

    private Zone zone(String name, ZoneType type) {
        Zone zone = zones.findByNameIgnoreCase(name).orElse(null);
        if (zone != null) {
            return zone;
        }
        zone = new Zone();
        zone.setName(name);
        zone.setType(type);
        zone.setEnabled(true);
        return zones.save(zone);
    }

    private void request(
            String code, String justification, Person requester, Person recipient,
            RequestStatus status, RequestPriority priority, boolean urgent,
            Set<Zone> requestZones, int accessDays) {
        AccessRequest request = new AccessRequest();
        request.setCode(code);
        request.setJustification(justification);
        request.setRequester(requester);
        request.setRecipient(recipient);
        request.setStatus(status);
        request.setPriority(priority);
        request.setUrgent(urgent);
        request.setZones(new LinkedHashSet<>(requestZones));
        request.setAccessDays(accessDays);
        request.setTags(Set.of("demo"));
        requests.save(request);
    }
}
