package com.telious.worksphere.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.lang.NonNull;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.core.userdetails.UserDetails;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

/**
 * Authenticates REST requests that carry a {@code Authorization: Bearer <jwt>}
 * header. Runs once per request. If the token is valid we load the (fresh) user
 * from the database so that disabled/locked accounts are rejected even if their
 * token has not expired yet, then populate the SecurityContext.
 *
 * <p>Only engages for {@code /api/**}; the Thymeleaf UI keeps using session auth.
 * Not a {@code @Component}: it is instantiated by {@code SecurityConfig} and added
 * to the API filter chain there, which avoids Spring Boot auto-registering it
 * globally (and thus running it twice).
 */
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;
    private final CustomUserDetailsService userDetailsService;

    public JwtAuthenticationFilter(JwtService jwtService,
                                   CustomUserDetailsService userDetailsService) {
        this.jwtService = jwtService;
        this.userDetailsService = userDetailsService;
    }

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith("/api/");
    }

    @Override
    protected void doFilterInternal(@NonNull HttpServletRequest request,
                                    @NonNull HttpServletResponse response,
                                    @NonNull FilterChain filterChain)
            throws ServletException, IOException {

        String header = request.getHeader("Authorization");
        if (header == null || !header.startsWith("Bearer ")) {
            filterChain.doFilter(request, response);
            return;
        }

        String token = header.substring(7);
        Claims claims = jwtService.parse(token);

        if (claims != null && SecurityContextHolder.getContext().getAuthentication() == null) {
            String username = claims.getSubject();
            try {
                UserDetails user = userDetailsService.loadUserByUsername(username);
                if (user.isEnabled() && user.isAccountNonLocked()) {
                    var authentication = new UsernamePasswordAuthenticationToken(
                            user, null, user.getAuthorities());
                    authentication.setDetails(
                            new WebAuthenticationDetailsSource().buildDetails(request));
                    SecurityContextHolder.getContext().setAuthentication(authentication);
                }
            } catch (Exception ignored) {
                // Invalid/unknown user -> leave the context unauthenticated (401 later).
            }
        }

        filterChain.doFilter(request, response);
    }
}
