package com.telious.worksphere.security;

import com.telious.worksphere.domain.AppUser;
import com.telious.worksphere.repository.AppUserRepository;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tells Spring Security how to load a user by username. Spring then compares the
 * submitted password against the stored BCrypt hash using the configured
 * {@code PasswordEncoder}.
 *
 * <p>SECURITY: we throw the same {@link UsernameNotFoundException} for an unknown
 * user as Spring reports for a bad password, and the login page shows one generic
 * message - so an attacker cannot tell whether a username exists (user
 * enumeration defence).
 */
@Service
public class CustomUserDetailsService implements UserDetailsService {

    private final AppUserRepository appUserRepository;

    public CustomUserDetailsService(AppUserRepository appUserRepository) {
        this.appUserRepository = appUserRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public UserDetails loadUserByUsername(String username) throws UsernameNotFoundException {
        AppUser user = appUserRepository.findByUsername(username)
                .orElseThrow(() -> new UsernameNotFoundException("Invalid credentials"));
        return new SecurityUser(user);
    }
}
