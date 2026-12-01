package ru.mirea.accesscontrol.security;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.UUID;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;
import ru.mirea.accesscontrol.domain.Account;
import ru.mirea.accesscontrol.domain.ApiRole;

public record AccountPrincipal(
        UUID id,
        String username,
        String password,
        boolean enabled,
        boolean passwordChangeRequired,
        Collection<? extends GrantedAuthority> authorities) implements UserDetails {

    public static AccountPrincipal from(Account account) {
        List<GrantedAuthority> authorities = new ArrayList<>();
        for (ApiRole role : account.getRoles()) {
            authorities.add(new SimpleGrantedAuthority("ROLE_" + role.getName().name()));
        }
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
