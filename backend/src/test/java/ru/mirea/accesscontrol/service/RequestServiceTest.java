package ru.mirea.accesscontrol.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;

import jakarta.persistence.EntityManager;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.data.domain.Sort;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.PlatformTransactionManager;
import ru.mirea.accesscontrol.domain.AccessRequest;
import ru.mirea.accesscontrol.domain.OrganizationalRole;
import ru.mirea.accesscontrol.domain.Person;
import ru.mirea.accesscontrol.domain.RequestPriority;
import ru.mirea.accesscontrol.domain.RequestStatus;
import ru.mirea.accesscontrol.domain.Zone;
import ru.mirea.accesscontrol.domain.ZoneType;
import ru.mirea.accesscontrol.repository.AccessRequestRepository;
import ru.mirea.accesscontrol.repository.AccountRepository;
import ru.mirea.accesscontrol.repository.PersonRepository;
import ru.mirea.accesscontrol.repository.ZoneRepository;

@DataJpaTest
@ActiveProfiles("test")
class RequestServiceTest {
    @Autowired AccessRequestRepository requests;
    @Autowired PersonRepository people;
    @Autowired ZoneRepository zones;
    @Autowired AccountRepository accounts;
    @Autowired EntityManager entityManager;
    @Autowired PlatformTransactionManager transactionManager;

    @Test
    void priorityCoversEveryRule() {
        Zone publicZone = zone("Lobby", ZoneType.PUBLIC);
        Zone laboratory = zone("Lab", ZoneType.LABORATORY);
        Zone administrative = zone("Office", ZoneType.ADMINISTRATIVE);
        Zone service = zone("Server", ZoneType.SERVICE);

        assertThat(RequestService.calculatePriority(true, List.of(publicZone)))
                .isEqualTo(RequestPriority.HIGH);
        assertThat(RequestService.calculatePriority(false, List.of(service)))
                .isEqualTo(RequestPriority.HIGH);
        assertThat(RequestService.calculatePriority(false, List.of(laboratory)))
                .isEqualTo(RequestPriority.MEDIUM);
        assertThat(RequestService.calculatePriority(false, List.of(administrative)))
                .isEqualTo(RequestPriority.MEDIUM);
        assertThat(RequestService.calculatePriority(false, List.of(publicZone)))
                .isEqualTo(RequestPriority.LOW);
    }

    @Test
    void specificationFiltersAndSearchesUsingH2() throws Exception {
        OrganizationalRole role = new OrganizationalRole();
        role.setName("Employee");
        entityManager.persist(role);
        Person person = new Person();
        person.setOrganizationalRole(role);
        person.setFirstName("Ivan");
        person.setLastName("Petrov");
        people.save(person);
        Zone laboratory = zones.save(zone("Chemistry laboratory", ZoneType.LABORATORY));

        AccessRequest matching = request("REQ-2026-000001", "Night research", person, laboratory);
        matching.setTags(new LinkedHashSet<>(Set.of("science")));
        requests.save(matching);
        AccessRequest other = request("REQ-2026-000002", "Office visit", person, laboratory);
        other.setArchived(true);
        requests.save(other);
        requests.flush();

        RequestService service = new RequestService(
                requests, people, zones, accounts, mock(AuditService.class),
                transactionManager, false);
        var spec = service.buildSpecification(
                "science", laboratory.getId(), RequestStatus.NEW, false,
                RequestPriority.MEDIUM, "science", false, 5, 20, null, null);

        assertThat(requests.findAll(spec, Sort.by("code")))
                .extracting(AccessRequest::getCode)
                .containsExactly("REQ-2026-000001");
    }

    private AccessRequest request(
            String code, String justification, Person person, Zone zone) throws Exception {
        var constructor = AccessRequest.class.getDeclaredConstructor();
        constructor.setAccessible(true);
        AccessRequest request = constructor.newInstance();
        request.setCode(code);
        request.setJustification(justification);
        request.setStatus(RequestStatus.NEW);
        request.setAccessDays(10);
        request.setUrgent(false);
        request.setPriority(RequestPriority.MEDIUM);
        request.setRequester(person);
        request.setRecipient(person);
        request.setZones(new LinkedHashSet<>(Set.of(zone)));
        return request;
    }

    private Zone zone(String name, ZoneType type) {
        Zone zone = new Zone();
        zone.setName(name);
        zone.setType(type);
        return zone;
    }
}
