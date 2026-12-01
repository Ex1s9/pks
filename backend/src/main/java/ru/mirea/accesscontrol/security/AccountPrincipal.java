package ru.mirea.accesscontrol.security;

import java.util.Collection;
import java.util.UUID;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import ru.mirea.accesscontrol.domain.Account;

public record AccountPrincipal(
        UUID id,
        String username,
        String password,
        boolean enabled,
        boolean passwordChangeRequired,
        Collection<? extends GrantedAuthority> authorities) implements UserDetails {

    public static AccountPrincipal from(Account account) {
        var authorities = account.getRoles().stream()
                .map(role -> new SimpleGrantedAuthority("ROLE_" + role.getName().name()))
                .toList();
        return new AccountPrincipal(
                account.getId(), account.getEmail(), account.getPasswordHash(),
                account.isEnabled(), account.isPasswordChangeRequired(), authorities);
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return username;
    }

    @Override
    public boolean isAccountNonExpired() {
        return true;
    }

    @Override
    public boolean isAccountNonLocked() {
        return true;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }
}
