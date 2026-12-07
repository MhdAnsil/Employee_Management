package com.telious.worksphere.domain;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

/**
 * A login account. Deliberately separate from {@link Employee}: authentication
 * data (password hash, lock state, role) is security-sensitive and should not be
 * mixed with ordinary HR data.
 *
 * <p>Named {@code AppUser} (table {@code APP_USER}) because "USER" is a reserved
 * word in Oracle.
 *
 * <p>SECURITY: we store only a BCrypt <em>hash</em>, never the plaintext
 * password. The lockout fields support brute-force defence.
 */
@Entity
@Table(name = "APP_USER")
public class AppUser {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "USER_ID")
    private Long id;

    @Column(name = "USERNAME", nullable = false, unique = true, length = 60)
    private String username;

    /** BCrypt hash (60 chars). Never logged, never returned in any DTO/API. */
    @Column(name = "PASSWORD_HASH", nullable = false, length = 100)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "ROLE", nullable = false, length = 20)
    private Role role;

    /** Disabled accounts cannot log in at all. */
    @Column(name = "ENABLED", nullable = false)
    private boolean enabled = true;

    /** Consecutive failed logins; reset to 0 on success. */
    @Column(name = "FAILED_ATTEMPTS", nullable = false)
    private int failedAttempts = 0;

    /** If set and in the future, the account is temporarily locked. */
    @Column(name = "LOCKED_UNTIL")
    private LocalDateTime lockedUntil;

    /** The employee this account belongs to (one account per employee). */
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "EMP_ID", unique = true)
    private Employee employee;

    protected AppUser() {
    }

    public AppUser(String username, String passwordHash, Role role, Employee employee) {
        this.username = username;
        this.passwordHash = passwordHash;
        this.role = role;
        this.employee = employee;
    }

    /** True if the account is locked right now. */
    public boolean isCurrentlyLocked() {
        return lockedUntil != null && lockedUntil.isAfter(LocalDateTime.now());
    }

    public Long getId() {
        return id;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public void setPasswordHash(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void setEnabled(boolean enabled) {
        this.enabled = enabled;
    }

    public int getFailedAttempts() {
        return failedAttempts;
    }

    public void setFailedAttempts(int failedAttempts) {
        this.failedAttempts = failedAttempts;
    }

    public LocalDateTime getLockedUntil() {
        return lockedUntil;
    }

    public void setLockedUntil(LocalDateTime lockedUntil) {
        this.lockedUntil = lockedUntil;
    }

    public Employee getEmployee() {
        return employee;
    }

    public void setEmployee(Employee employee) {
        this.employee = employee;
    }
}
