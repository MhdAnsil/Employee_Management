package com.telious.worksphere.security;

import org.springframework.context.event.EventListener;
import org.springframework.security.authentication.AuthenticationServiceException;
import org.springframework.security.authentication.LockedException;
import org.springframework.security.authentication.event.AbstractAuthenticationFailureEvent;
import org.springframework.security.authentication.event.AuthenticationSuccessEvent;
import org.springframework.stereotype.Component;

/**
 * Bridges Spring Security's authentication events to our lockout counter and the
 * audit log. Spring publishes these events automatically for form-login attempts.
 */
@Component
public class AuthenticationEventListener {

    private final LoginAttemptService loginAttemptService;
    private final AuditService auditService;

    public AuthenticationEventListener(LoginAttemptService loginAttemptService,
                                       AuditService auditService) {
        this.loginAttemptService = loginAttemptService;
        this.auditService = auditService;
    }

    @EventListener
    public void onSuccess(AuthenticationSuccessEvent event) {
        String username = event.getAuthentication().getName();
        loginAttemptService.loginSucceeded(username);
        auditService.recordAuth(username, "LOGIN_SUCCESS", "Form login succeeded");
    }

    @EventListener
    public void onFailure(AbstractAuthenticationFailureEvent event) {
        String username = event.getAuthentication().getName();

        // A LockedException means the account was already locked; don't double-count.
        if (event.getException() instanceof LockedException) {
            auditService.recordAuth(username, "LOGIN_BLOCKED", "Attempt on locked account");
            return;
        }
        // Infrastructure problems (e.g. DB down) are not failed credentials.
        if (event.getException() instanceof AuthenticationServiceException) {
            auditService.recordAuth(username, "LOGIN_ERROR", "Authentication service error");
            return;
        }

        loginAttemptService.loginFailed(username);
        auditService.recordAuth(username, "LOGIN_FAILURE", "Bad credentials");
    }
}
