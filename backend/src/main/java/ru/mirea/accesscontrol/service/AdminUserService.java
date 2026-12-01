package ru.mirea.accesscontrol.service;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.accesscontrol.domain.Account;
import ru.mirea.accesscontrol.domain.ApiRole;
import ru.mirea.accesscontrol.domain.ApiRoleName;
import ru.mirea.accesscontrol.domain.OrganizationalRole;
import ru.mirea.accesscontrol.domain.Person;
import ru.mirea.accesscontrol.dto.admin.AdminDtos.TemporaryPasswordResponse;
import ru.mirea.accesscontrol.dto.admin.AdminDtos.UserCreate;
import ru.mirea.accesscontrol.dto.admin.AdminDtos.UserResponse;
import ru.mirea.accesscontrol.dto.admin.AdminDtos.UserUpdate;
import ru.mirea.accesscontrol.error.ApiException;
import ru.mirea.accesscontrol.repository.AccountRepository;
import ru.mirea.accesscontrol.repository.ApiRoleRepository;
import ru.mirea.accesscontrol.repository.OrganizationalRoleRepository;
import ru.mirea.accesscontrol.repository.PersonRepository;
import ru.mirea.accesscontrol.repository.RefreshSessionRepository;
import ru.mirea.accesscontrol.security.CurrentAccountService;
import ru.mirea.accesscontrol.validation.PasswordPolicy;

@Service
public class AdminUserService {
    private static final SecureRandom RANDOM = new SecureRandom();
    private static final String LOWER = "abcdefghijkmnopqrstuvwxyz";
    private static final String UPPER = "ABCDEFGHJKLMNPQRSTUVWXYZ";
    private static final String DIGITS = "23456789";
    private static final String SYMBOLS = "!@#$%";

    private final AccountRepository accounts;
    private final CurrentAccountService currentAccount;
    private final PersonRepository people;
    private final OrganizationalRoleRepository organizationalRoles;
    private final ApiRoleRepository apiRoles;
    private final RefreshSessionRepository sessions;
    private final PasswordEncoder passwordEncoder;
    private final AuditService audit;

    public AdminUserService(
            AccountRepository accounts, PersonRepository people,
            OrganizationalRoleRepository organizationalRoles, ApiRoleRepository apiRoles,
            RefreshSessionRepository sessions, PasswordEncoder passwordEncoder, AuditService audit,
            CurrentAccountService currentAccount) {
        this.accounts = accounts;
        this.currentAccount = currentAccount;
        this.people = people;
        this.organizationalRoles = organizationalRoles;
        this.apiRoles = apiRoles;
        this.sessions = sessions;
        this.passwordEncoder = passwordEncoder;
        this.audit = audit;
    }

    @Transactional(readOnly = true)
    public Page<UserResponse> list(int page, int size) {
        checkPage(page, size);
        return accounts.findAll(PageRequest.of(page, size, Sort.by("email"))).map(this::response);
    }

    @Transactional
    public TemporaryPasswordResponse create(UserCreate body, Authentication authentication) {
        String email = normalizeEmail(body.email());
        if (accounts.findByEmailIgnoreCase(email).isPresent()) {
            throw new ApiException(HttpStatus.CONFLICT, "Email already exists");
        }
        OrganizationalRole organizationalRole = resolveOrganizationalRole(body);
        Person person = new Person();
        applyName(person, body.firstName(), body.lastName(), body.middleName());
        person.setOrganizationalRole(organizationalRole);
        people.save(person);

        String password = body.temporaryPassword();
        if (password == null || password.isBlank()) {
            password = temporaryPassword();
        }
        validatePassword(password);
        Account account = new Account();
        account.setPerson(person);
        account.setEmail(email);
        account.setRoles(resolveApiRoles(body.roles()));
        account.setEnabled(body.enabled());
        account.setPasswordHash(passwordEncoder.encode(password));
        account.setPasswordChangeRequired(true);
        account = accounts.save(account);
        audit.write(currentAccount.get(authentication), "USER_CREATE", "ACCOUNT", account.getId(),
                "Created user " + account.getEmail());
        return new TemporaryPasswordResponse(response(account), password);
    }

    @Transactional
    public UserResponse update(UUID id, UserUpdate body, Authentication authentication) {
        Account account = require(id);
        String email = normalizeEmail(body.email());
        Account other = accounts.findByEmailIgnoreCase(email).orElse(null);
        if (other != null && !other.getId().equals(id)) {
            throw new ApiException(HttpStatus.CONFLICT, "Email already exists");
        }
        applyName(account.getPerson(), body.firstName(), body.lastName(), body.middleName());
        account.setEmail(email);
        account.setRoles(resolveApiRoles(body.roles()));
        account.setEnabled(body.enabled());
        if (!body.enabled()) {
            sessions.revokeAllByAccountId(id, Instant.now());
        }
        audit.write(currentAccount.get(authentication), "USER_UPDATE", "ACCOUNT", id,
                "Updated user " + account.getEmail());
        return response(account);
    }

    @Transactional
    public TemporaryPasswordResponse resetPassword(UUID id, Authentication authentication) {
        Account account = require(id);
        String password = temporaryPassword();
        account.setPasswordHash(passwordEncoder.encode(password));
        account.setPasswordChangeRequired(true);
        account.setFailedLoginAttempts(0);
        account.setLockedUntil(null);
        sessions.revokeAllByAccountId(id, Instant.now());
        audit.write(currentAccount.get(authentication), "USER_PASSWORD_RESET", "ACCOUNT", id,
                "Reset password for " + account.getEmail());
        return new TemporaryPasswordResponse(response(account), password);
    }

    private OrganizationalRole resolveOrganizationalRole(UserCreate body) {
        if (body.organizationalRoleId() != null) {
            return organizationalRoles.findById(body.organizationalRoleId())
                    .orElseThrow(() -> new ApiException(HttpStatus.BAD_REQUEST,
                            "Organizational role not found"));
        }
        if (body.organizationalRoleName() == null || body.organizationalRoleName().isBlank()) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "organizationalRoleId or organizationalRoleName is required");
        }
        String name = body.organizationalRoleName().trim();
        OrganizationalRole role = organizationalRoles.findByNameIgnoreCase(name).orElse(null);
        if (role != null) {
            return role;
        }
        role = new OrganizationalRole();
        role.setName(name);
        return organizationalRoles.save(role);
    }

    private Set<ApiRole> resolveApiRoles(Set<ApiRoleName> names) {
        List<ApiRole> found = apiRoles.findAllById(names);
        if (found.size() != names.size()) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Unknown API role");
        }
        return new LinkedHashSet<>(found);
    }

    private Account require(UUID id) {
        return accounts.findWithRolesById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private void applyName(Person person, String firstName, String lastName, String middleName) {
        person.setFirstName(firstName.trim());
        person.setLastName(lastName.trim());
        person.setMiddleName(middleName == null || middleName.isBlank() ? null : middleName.trim());
    }

    private UserResponse response(Account account) {
        Person person = account.getPerson();
        OrganizationalRole role = person.getOrganizationalRole();
        Set<ApiRoleName> roles = new LinkedHashSet<>();
        for (ApiRole apiRole : account.getRoles()) {
            roles.add(apiRole.getName());
        }
        return new UserResponse(account.getId(), person.getId(), person.getFirstName(),
                person.getLastName(), person.getMiddleName(), role.getId(), role.getName(),
                account.getEmail(), roles, account.isEnabled(), account.isPasswordChangeRequired(),
                account.getCreatedAt(), account.getUpdatedAt());
    }

    private String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private void checkPage(int page, int size) {
        if (page < 0 || size < 1 || size > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Page must be >= 0 and size between 1 and 100");
        }
    }

    private void validatePassword(String password) {
        if (!PasswordPolicy.isValid(password) || password.length() > 100) {
            throw new ApiException(HttpStatus.BAD_REQUEST,
                    "Temporary password must contain upper/lower case letters and a digit");
        }
    }

    private String temporaryPassword() {
        String all = LOWER + UPPER + DIGITS + SYMBOLS;
        StringBuilder value = new StringBuilder();
        value.append(random(LOWER)).append(random(UPPER)).append(random(DIGITS)).append(random(SYMBOLS));
        while (value.length() < 14) {
            value.append(random(all));
        }
        char[] chars = value.toString().toCharArray();
        for (int i = chars.length - 1; i > 0; i--) {
            int j = RANDOM.nextInt(i + 1);
            char swap = chars[i];
            chars[i] = chars[j];
            chars[j] = swap;
        }
        return new String(chars);
    }

    private char random(String alphabet) {
        return alphabet.charAt(RANDOM.nextInt(alphabet.length()));
    }
}
