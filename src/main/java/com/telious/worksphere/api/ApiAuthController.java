package com.telious.worksphere.api;

import com.telious.worksphere.dto.ApiLoginRequest;
import com.telious.worksphere.dto.ApiTokenResponse;
import com.telious.worksphere.security.JwtService;
import com.telious.worksphere.security.SecurityUser;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.AuthenticationException;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Token endpoint for the REST API. Exchanges valid credentials for a short-lived
 * JWT. Uses the SAME authentication machinery as the web login, so account
 * lockout and audit logging apply to API logins too.
 */
@RestController
@RequestMapping("/api/auth")
public class ApiAuthController {

    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public ApiAuthController(AuthenticationManager authenticationManager, JwtService jwtService) {
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @PostMapping("/login")
    public ResponseEntity<?> login(@Valid @RequestBody ApiLoginRequest request) {
        try {
            Authentication authentication = authenticationManager.authenticate(
                    new UsernamePasswordAuthenticationToken(request.username(), request.password()));
            SecurityUser user = (SecurityUser) authentication.getPrincipal();
            String token = jwtService.generateToken(user);
            return ResponseEntity.ok(
                    ApiTokenResponse.bearer(token, jwtService.getExpirationSeconds()));
        } catch (AuthenticationException ex) {
            // Generic message - never reveal whether it was the username or password,
            // or that the account is locked (user-enumeration defence).
            ProblemDetail problem = ProblemDetail.forStatusAndDetail(
                    HttpStatus.UNAUTHORIZED, "Invalid credentials");
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(problem);
        }
    }
}
