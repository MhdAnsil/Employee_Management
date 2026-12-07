package com.telious.worksphere.security;

import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Convenience accessor for the currently authenticated principal. Used by the
 * service layer for audit attribution and object-level ownership checks.
 */
@Component
public class CurrentUser {

    public Optional<SecurityUser> get() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.getPrincipal() instanceof SecurityUser su) {
            return Optional.of(su);
        }
        return Optional.empty();
    }

    public String username() {
        return get().map(SecurityUser::getUsername).orElse("SYSTEM");
    }

    public Long employeeId() {
        return get().map(SecurityUser::getEmployeeId).orElse(null);
    }

    /** True if the current user holds the given role (name without the ROLE_ prefix). */
    public boolean hasRole(String role) {
        return get()
                .map(su -> su.getAuthorities().stream()
                        .anyMatch(a -> a.getAuthority().equals("ROLE_" + role)))
                .orElse(false);
    }

    public boolean isAdmin() {
        return hasRole("ADMIN");
    }

    public boolean isManager() {
        return hasRole("MANAGER");
    }
}
