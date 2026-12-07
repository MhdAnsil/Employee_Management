package com.telious.worksphere.config;

import com.telious.worksphere.security.CustomUserDetailsService;
import com.telious.worksphere.security.JwtAuthenticationFilter;
import com.telious.worksphere.security.JwtService;
import com.telious.worksphere.security.RateLimitFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.security.web.authentication.www.BasicAuthenticationFilter;
import org.springframework.security.web.header.writers.ReferrerPolicyHeaderWriter.ReferrerPolicy;
import org.springframework.security.web.header.writers.StaticHeadersWriter;
import org.springframework.security.web.authentication.HttpStatusEntryPoint;
import org.springframework.security.web.session.HttpSessionEventPublisher;

/**
 * The heart of the application's security. Two independent filter chains:
 *
 * <ol>
 *   <li><b>API chain</b> ({@code /api/**}) - stateless, JWT bearer auth, no CSRF
 *       (there is no browser session/cookie to forge), 401 on missing/invalid token.</li>
 *   <li><b>Web chain</b> (everything else) - session-based form login, CSRF on,
 *       role-based page access.</li>
 * </ol>
 *
 * Both chains send the same hardened HTTP security headers.
 *
 * <p>{@code @EnableMethodSecurity} turns on {@code @PreAuthorize} checks used in
 * the service layer for fine-grained, object-level authorization.
 */
@Configuration
@EnableMethodSecurity
public class SecurityConfig {

    private final CustomUserDetailsService userDetailsService;
    private final JwtService jwtService;
    private final int loginRateLimitPerMinute;

    public SecurityConfig(CustomUserDetailsService userDetailsService,
                          JwtService jwtService,
                          @Value("${worksphere.security.login-rate-limit-per-minute:10}") int loginRateLimitPerMinute) {
        this.userDetailsService = userDetailsService;
        this.jwtService = jwtService;
        this.loginRateLimitPerMinute = loginRateLimitPerMinute;
    }

    /**
     * Password hashing. BCrypt is a deliberately slow, salted adaptive hash -
     * the right tool for passwords. Strength 12 = 2^12 rounds.
     */
    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(12);
    }

    /** Exposes the authentication manager so the API login endpoint can use it. */
    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    /** Needed for concurrent-session control to detect session destruction. */
    @Bean
    public HttpSessionEventPublisher httpSessionEventPublisher() {
        return new HttpSessionEventPublisher();
    }

    // ------------------------------------------------------------------ API
    @Bean
    @Order(1)
    public SecurityFilterChain apiFilterChain(HttpSecurity http) throws Exception {
        JwtAuthenticationFilter jwtFilter = new JwtAuthenticationFilter(jwtService, userDetailsService);

        http
                .securityMatcher("/api/**")
                // Stateless API: no session, so CSRF tokens are neither needed nor possible.
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers("/api/auth/login").permitAll()
                        .requestMatchers("/api/employees/**").hasAnyRole("ADMIN", "MANAGER")
                        .anyRequest().authenticated())
                // Missing/invalid token -> 401 (not a redirect to the HTML login page).
                .exceptionHandling(ex -> ex.authenticationEntryPoint(
                        new HttpStatusEntryPoint(HttpStatus.UNAUTHORIZED)))
                .addFilterBefore(new RateLimitFilter(loginRateLimitPerMinute), UsernamePasswordAuthenticationFilter.class)
                .addFilterBefore(jwtFilter, BasicAuthenticationFilter.class);

        applySecurityHeaders(http);
        return http.build();
    }

    // ------------------------------------------------------------------ Web UI
    @Bean
    @Order(2)
    public SecurityFilterChain webFilterChain(HttpSecurity http) throws Exception {
        http
                .authorizeHttpRequests(auth -> auth
                        // Public assets + the login page.
                        .requestMatchers("/login", "/css/**", "/js/**", "/images/**", "/favicon.ico", "/error").permitAll()
                        // Admin-only areas.
                        .requestMatchers("/admin/**", "/audit/**").hasRole("ADMIN")
                        // All employee mutations (create/update/delete) require ADMIN...
                        .requestMatchers(HttpMethod.POST, "/employees", "/employees/**").hasRole("ADMIN")
                        // ...as do the pages that start those mutations.
                        .requestMatchers("/employees/new", "/employees/*/edit").hasRole("ADMIN")
                        // Leave approvals: managers and admins.
                        .requestMatchers("/leave/*/approve", "/leave/*/reject", "/leave/approvals").hasAnyRole("ADMIN", "MANAGER")
                        .anyRequest().authenticated())
                .formLogin(form -> form
                        .loginPage("/login")
                        .loginProcessingUrl("/login")
                        .defaultSuccessUrl("/dashboard", true)
                        .failureUrl("/login?error")
                        .permitAll())
                .logout(logout -> logout
                        .logoutUrl("/logout")
                        .logoutSuccessUrl("/login?logout")
                        .invalidateHttpSession(true)
                        .clearAuthentication(true)
                        .deleteCookies("JSESSIONID")
                        .permitAll())
                .sessionManagement(session -> session
                        // Default is changeSessionId() = session-fixation protection.
                        .maximumSessions(1)              // one active session per account
                        .maxSessionsPreventsLogin(false) // newest login wins, old one is ended
                )
                // CSRF stays ON for the web chain (Thymeleaf forms include the token).
                .addFilterBefore(new RateLimitFilter(loginRateLimitPerMinute), UsernamePasswordAuthenticationFilter.class);

        applySecurityHeaders(http);
        return http.build();
    }

    /**
     * Hardened response headers applied to both chains:
     * <ul>
     *   <li>CSP - restricts where scripts/styles/images may load from (XSS defence).
     *       script-src is 'self' only; no external CDNs are used.</li>
     *   <li>X-Frame-Options: DENY - clickjacking defence.</li>
     *   <li>HSTS - force HTTPS once TLS is enabled (only emitted over HTTPS).</li>
     *   <li>Referrer-Policy, Permissions-Policy, X-Content-Type-Options (nosniff).</li>
     * </ul>
     */
    private void applySecurityHeaders(HttpSecurity http) throws Exception {
        http.headers(headers -> headers
                .contentSecurityPolicy(csp -> csp.policyDirectives(
                        "default-src 'self'; "
                                + "script-src 'self'; "
                                + "style-src 'self' 'unsafe-inline'; "
                                + "img-src 'self' data:; "
                                + "font-src 'self'; "
                                + "form-action 'self'; "
                                + "frame-ancestors 'none'; "
                                + "base-uri 'self'; "
                                + "object-src 'none'"))
                .frameOptions(frame -> frame.deny())
                .httpStrictTransportSecurity(hsts -> hsts
                        .includeSubDomains(true)
                        .maxAgeInSeconds(31_536_000))
                .referrerPolicy(ref -> ref.policy(ReferrerPolicy.SAME_ORIGIN))
                // Permissions-Policy has had an unstable fluent API across versions;
                // a static header writer is version-proof and explicit.
                .addHeaderWriter(new StaticHeadersWriter(
                        "Permissions-Policy", "geolocation=(), microphone=(), camera=()"))
                // X-Content-Type-Options: nosniff is on by default; kept explicit for clarity.
                .contentTypeOptions(opts -> {
                })
        );
    }
}
