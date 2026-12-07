package com.telious.worksphere.security;

import com.telious.worksphere.domain.AppUser;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetails;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * The authenticated principal. Wraps an {@link AppUser} and also carries the
 * linked {@code employeeId}, which the service layer uses for ownership checks
 * (so an employee can only touch their own records - IDOR defence).
 *
 * <p>Implements Spring Security's {@link UserDetails}. Note {@code isAccountNonLocked}
 * reflects the DB lock state, enforcing account lockout at authentication time.
 */
public class SecurityUser implements UserDetails {

    private final Long userId;
    private final Long employeeId;
    private final String username;
    private final String passwordHash;
    private final boolean enabled;
    private final boolean accountNonLocked;
    private final List<GrantedAuthority> authorities;

    public SecurityUser(AppUser user) {
        this.userId = user.getId();
        this.employeeId = user.getEmployee() != null ? user.getEmployee().getId() : null;
        this.username = user.getUsername();
        this.passwordHash = user.getPasswordHash();
        this.enabled = user.isEnabled();
        this.accountNonLocked = !user.isCurrentlyLocked();
        // Spring's hasRole("ADMIN") looks for authority "ROLE_ADMIN".
        this.authorities = List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()));
    }

    public Long getUserId() {
        return userId;
    }

    public Long getEmployeeId() {
        return employeeId;
    }

    @Override
    public Collection<? extends GrantedAuthority> getAuthorities() {
        return authorities;
    }

    @Override
    public String getPassword() {
        return passwordHash;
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
        return accountNonLocked;
    }

    @Override
    public boolean isCredentialsNonExpired() {
        return true;
    }

    @Override
    public boolean isEnabled() {
        return enabled;
    }

    // equals/hashCode by username so Spring Security's session registry correctly
    // groups a user's sessions for the concurrent-session limit.
    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof SecurityUser other)) {
            return false;
        }
        return Objects.equals(username, other.username);
    }

    @Override
    public int hashCode() {
        return Objects.hash(username);
    }
}
