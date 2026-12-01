package ru.mirea.accesscontrol.security;

import java.util.UUID;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.mirea.accesscontrol.repository.AccountRepository;

@Service
public class AccountUserDetailsService implements UserDetailsService {
    private final AccountRepository accounts;

    public AccountUserDetailsService(AccountRepository accounts) {
        this.accounts = accounts;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) {
        return AccountPrincipal.from(accounts.findByEmailIgnoreCase(username)
                .orElseThrow(() -> new UsernameNotFoundException("Account not found")));
    }

    @Transactional(readOnly = true)
    public AccountPrincipal loadById(UUID id) {
        return AccountPrincipal.from(accounts.findWithRolesById(id)
                .orElseThrow(() -> new UsernameNotFoundException("Account not found")));
    }
}
