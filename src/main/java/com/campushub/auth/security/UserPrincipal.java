package com.campushub.auth.security;

import com.campushub.auth.entity.Role;
import com.campushub.user.entity.User;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;

/**
 * Spring Security adapter for a CampusHub user.
 */
public class UserPrincipal implements UserDetails {

    private final String email;
    private final String password;
    private final boolean enabled;
    private final boolean verified;
    private final Role role;

    /**
     * Creates a principal from a user entity.
     *
     * @param user user entity
     */
    public UserPrincipal(User user) {
        this.email = user.getEmail();
        this.password = user.getPassword();
        this.enabled = user.isEnabled();
        this.verified = user.isVerified();
        this.role = user.getRole();
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return List.of(new SimpleGrantedAuthority(role.getAuthority()));
    }

    @Override
    public String getPassword() {
        return password;
    }

    @Override
    public String getUsername() {
        return email;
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

    /**
     * Returns whether the account has been verified.
     *
     * @return verification flag
     */
    public boolean isVerified() {
        return verified;
    }
}