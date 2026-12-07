package com.telious.worksphere.security;

import com.telious.worksphere.domain.AppUser;
import com.telious.worksphere.repository.AppUserRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

/**
 * Brute-force defence: tracks consecutive failed logins per account and locks the
 * account for a cooldown once the threshold is reached. Thresholds come from
 * {@code application.yml} ({@code worksphere.security.*}).
 *
 * <p>The lock is enforced at authentication time by
 * {@link SecurityUser#isAccountNonLocked()} (which reads {@code lockedUntil}).
 */
@Service
public class LoginAttemptService {

    private final AppUserRepository appUserRepository;
    private final int maxFailedAttempts;
    private final int lockoutMinutes;

    public LoginAttemptService(AppUserRepository appUserRepository,
                               @Value("${worksphere.security.max-failed-attempts:5}") int maxFailedAttempts,
                               @Value("${worksphere.security.lockout-minutes:15}") int lockoutMinutes) {
        this.appUserRepository = appUserRepository;
        this.maxFailedAttempts = maxFailedAttempts;
        this.lockoutMinutes = lockoutMinutes;
    }

    /** Called after a failed login. Increments the counter and may lock the account. */
    @Transactional
    public void loginFailed(String username) {
        appUserRepository.findByUsername(username).ifPresent(user -> {
            int attempts = user.getFailedAttempts() + 1;
            user.setFailedAttempts(attempts);
            if (attempts >= maxFailedAttempts) {
                user.setLockedUntil(LocalDateTime.now().plusMinutes(lockoutMinutes));
            }
            appUserRepository.save(user);
        });
    }

    /** Called after a successful login. Clears the counter and any expired lock. */
    @Transactional
    public void loginSucceeded(String username) {
        appUserRepository.findByUsername(username).ifPresent(user -> {
            if (user.getFailedAttempts() != 0 || user.getLockedUntil() != null) {
                user.setFailedAttempts(0);
                user.setLockedUntil(null);
                appUserRepository.save(user);
            }
        });
    }

    /** Clears a lock whose cooldown has elapsed (so the next attempt is allowed). */
    @Transactional
    public void unlockIfExpired(String username) {
        appUserRepository.findByUsername(username).ifPresent(user -> {
            if (user.getLockedUntil() != null && user.getLockedUntil().isBefore(LocalDateTime.now())) {
                user.setFailedAttempts(0);
                user.setLockedUntil(null);
                appUserRepository.save(user);
            }
        });
    }
}
