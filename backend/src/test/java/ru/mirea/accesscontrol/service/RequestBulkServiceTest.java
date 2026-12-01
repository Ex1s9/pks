package ru.mirea.accesscontrol.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;

import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.accesscontrol.domain.AccessRequest;
import ru.mirea.accesscontrol.domain.Account;
import ru.mirea.accesscontrol.domain.OrganizationalRole;
import ru.mirea.accesscontrol.domain.Person;
import ru.mirea.accesscontrol.dto.request.RequestDtos.BulkOperation;
import ru.mirea.accesscontrol.dto.request.RequestDtos.BulkRequest;
import ru.mirea.accesscontrol.repository.AccessRequestRepository;
import ru.mirea.accesscontrol.repository.AccountRepository;
import ru.mirea.accesscontrol.repository.OrganizationalRoleRepository;
import ru.mirea.accesscontrol.repository.PersonRepository;
import ru.mirea.accesscontrol.security.AccountPrincipal;
import ru.mirea.accesscontrol.security.CurrentAccountService;

@DataJpaTest
@ActiveProfiles("test")
@Import({RequestService.class, RequestBulkService.class, CurrentAccountService.class})
class RequestBulkServiceTest {
    @Autowired RequestBulkService bulk;
    @Autowired AccessRequestRepository requests;
    @Autowired AccountRepository accounts;
    @Autowired PersonRepository people;
    @Autowired OrganizationalRoleRepository roles;
    @MockitoBean AuditService audit;

    @Test
    @Transactional(propagation = Propagation.NOT_SUPPORTED)
    void failedItemRollsBackAndOtherItemsAreCommitted() {
        OrganizationalRole role = new OrganizationalRole();
        role.setName("Bulk operator");
        role = roles.save(role);
        Person person = new Person();
        person.setFirstName("Ivan");
        person.setLastName("Petrov");
        person.setOrganizationalRole(role);
        person = people.save(person);
        Account account = new Account();
        account.setEmail("bulk@example.org");
        account.setPasswordHash("test-hash");
        account.setPerson(person);
        account = accounts.save(account);
        AccountPrincipal principal = AccountPrincipal.from(account);
        var authentication = new UsernamePasswordAuthenticationToken(
                principal, null, principal.getAuthorities());

        AccessRequest first = saveRequest("BULK-001", person);
        AccessRequest failed = saveRequest("BULK-002", person);
        AccessRequest last = saveRequest("BULK-003", person);
        UUID missing = UUID.randomUUID();
        doThrow(new IllegalStateException("Audit unavailable"))
                .when(audit).write(any(Account.class), eq("REQUEST_BULK"),
                        eq("ACCESS_REQUEST"), eq(failed.getId()), anyString());

        var result = bulk.apply(new BulkRequest(BulkOperation.ARCHIVE,
                List.of(first.getId(), missing, failed.getId(), last.getId()), null, null), authentication);

        assertThat(result.successes()).containsExactly(first.getId(), last.getId());
        assertThat(result.errors()).extracting(error -> error.id()).containsExactly(missing, failed.getId());
        assertThat(requests.findById(first.getId()).orElseThrow().isArchived()).isTrue();
        assertThat(requests.findById(failed.getId()).orElseThrow().isArchived()).isFalse();
        assertThat(requests.findById(last.getId()).orElseThrow().isArchived()).isTrue();
    }

    private AccessRequest saveRequest(String code, Person person) {
        AccessRequest request = new AccessRequest();
        request.setCode(code);
        request.setJustification("Bulk operation test");
        request.setAccessDays(10);
        request.setRequester(person);
        request.setRecipient(person);
        return requests.saveAndFlush(request);
    }
}
