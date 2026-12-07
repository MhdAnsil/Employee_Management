package com.telious.worksphere.security;

import com.telious.worksphere.domain.AppUser;
import com.telious.worksphere.domain.Role;
import com.telious.worksphere.repository.AppUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Verifies brute-force lockout after the configured number of failed attempts. */
class LoginAttemptServiceTest {

    private AppUserRepository repo;
    private LoginAttemptService service;
    private AppUser user;

    @BeforeEach
    void setUp() {
        repo = mock(AppUserRepository.class);
        // max 3 failed attempts, 15-minute lockout
        service = new LoginAttemptService(repo, 3, 15);
        user = new AppUser("bob", "hash", Role.EMPLOYEE, null);
        when(repo.findByUsername("bob")).thenReturn(Optional.of(user));
        when(repo.save(any(AppUser.class))).thenAnswer(inv -> inv.getArgument(0));
    }

    @Test
    void locksAfterThreeFailures() {
        service.loginFailed("bob");
        assertThat(user.isCurrentlyLocked()).isFalse();
        service.loginFailed("bob");
        assertThat(user.isCurrentlyLocked()).isFalse();
        service.loginFailed("bob"); // third -> lock
        assertThat(user.getFailedAttempts()).isEqualTo(3);
        assertThat(user.isCurrentlyLocked()).isTrue();
    }

    @Test
    void successResetsCounter() {
        service.loginFailed("bob");
        service.loginFailed("bob");
        service.loginSucceeded("bob");
        assertThat(user.getFailedAttempts()).isZero();
        assertThat(user.getLockedUntil()).isNull();
    }
}
